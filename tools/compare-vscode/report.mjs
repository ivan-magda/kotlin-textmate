import { createHash } from "node:crypto";
import { readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { isDeepStrictEqual } from "node:util";

const digest = (value) => createHash("sha256").update(JSON.stringify(value)).digest("hex");
const size = (items) => new Set(items).size;

function summarize(documents) {
  const findings = documents.flatMap((doc) => doc.findings);
  const roots = (kind) => size(findings.filter((row) => row.kind === kind).map((row) => row.scope));
  const count = (kind) => findings.filter((row) => row.kind === kind).length;
  return {
    documents: documents.length,
    roots: size(documents.map((doc) => doc.scope)),
    lines: documents.reduce((total, doc) => total + doc.lineCount, 0),
    text: count("text"),
    depth: count("depth"),
    binary: count("binary"),
    any: documents.reduce((total, doc) => total + doc.differentLines, 0),
    timeouts: count("stoppedEarly"),
    textRoots: roots("text"),
    missingRoots: roots("missing"),
    fallbackRoots: roots("fallback"),
    fallbacks: count("fallback"),
    patterns: size(findings.filter((row) => row.kind === "fallback").map((row) => row.pattern)),
  };
}

function compareDocument({ suite, scope, file, lines }, reference, kotlin, grammarScopes, origins) {
  if (lines.length !== kotlin.rows.length || lines.length !== reference.rows.length) {
    throw new Error("Incomplete results for " + file);
  }

  const doc = { suite, scope, file };
  const findings = [];
  for (const pattern of kotlin.failed) {
    findings.push({ ...doc, kind: "fallback", pattern, candidates: origins.get(pattern) ?? [] });
  }
  const missing = new Set([...kotlin.missing, ...reference.missing]);
  if (missing.size) {
    const available = grammarScopes.filter((name) => missing.has(name));
    findings.push({ ...doc, kind: "missing", available, kotlin: kotlin.missing, reference: reference.missing });
  }

  let differentLines = 0;
  for (const [index, source] of lines.entries()) {
    const actual = kotlin.rows[index];
    const expected = reference.rows[index];
    const differences = ["text", "binary", "depth"].filter(
      (kind) => !isDeepStrictEqual(actual[kind], expected[kind]),
    );
    // Even matching tokens are inconclusive if either engine stopped early.
    if (actual.stoppedEarly.some(Boolean) || expected.stoppedEarly.some(Boolean)) {
      differences.push("stoppedEarly");
    }
    if (differences.length === 0) continue;
    differentLines++;
    for (const kind of differences) {
      findings.push({ ...doc, kind, line: index + 1, source, kotlin: actual[kind], reference: expected[kind] });
    }
  }
  return { suite, scope, lineCount: lines.length, differentLines, findings };
}

export function compareDocuments(inputs, reference, kotlin) {
  const staticFindings = [];
  const origins = new Map();
  for (const { field, rejected } of kotlin.staticFailures) {
    staticFindings.push({ suite: "static", kind: "rejected", ...field, rejected });
    for (const pattern of rejected) {
      if (!origins.has(pattern)) origins.set(pattern, []);
      origins.get(pattern).push({ file: field.file, pointer: field.pointer });
    }
  }

  const grammarScopes = inputs.grammars.map((grammar) => grammar.scope);
  const documents = inputs.documents.map((doc, index) =>
    compareDocument(doc, reference.documents[index], kotlin.documents[index], grammarScopes, origins),
  );
  const findings = staticFindings.concat(documents.flatMap((doc) => doc.findings));

  const summary = {};
  for (const [suite, docs] of Object.entries(Object.groupBy(documents, (doc) => doc.suite))) {
    summary[suite] = summarize(docs);
  }
  return { summary, findings };
}

// Fingerprint the two complete rows. Counting lines or recording just their
// locations would let a second failure on a known bad line pass unnoticed.
function signature({ suite, scope, file, line, pointer, kind, ...detail }) {
  const site = line ?? pointer ?? detail.candidates?.[0]?.pointer ?? "-";
  return [suite, scope, file, site, kind, digest(detail)].join("\t");
}

export function compare(inputs, reference, kotlin, output) {
  const { summary, findings } = compareDocuments(inputs, reference, kotlin);
  console.table(summary);
  summary.static = {
    fields: kotlin.staticFailures.length,
    files: size(kotlin.staticFailures.map(({ field }) => field.file)),
    expressions: size(kotlin.staticFailures.map(({ field }) => field.source)),
  };
  console.log("Rejected static fields", summary.static);

  const expected = new Set(readFileSync(new URL("expected.tsv", import.meta.url), "utf8").split(/\r?\n/).filter(Boolean));
  const signatures = [];
  for (const row of findings) {
    if (row.suite === "extra") continue;
    const key = signature(row);
    row.status = expected.has(key) ? "known" : "new";
    signatures.push(key);
  }
  const actual = new Set(signatures.sort());
  const added = [...actual].filter((line) => !expected.has(line));
  const removed = [...expected].filter((line) => !actual.has(line));
  writeFileSync(join(output, "actual.tsv"), [...actual].map((line) => line + "\n").join(""));
  writeFileSync(join(output, "report.json"), JSON.stringify({ summary, findings, added, removed }, null, 2) + "\n");
  console.log("Report and current findings in", output);
  console.log(added.length, "new or changed findings,", removed.length, "previous findings gone.");
  for (const row of added) console.log("+", row);
  for (const row of removed) console.log("-", row);
  return !added.length && !findings.some((row) => row.kind === "stoppedEarly");
}
