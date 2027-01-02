import { createHash } from "node:crypto";
import { readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { isDeepStrictEqual } from "node:util";

const digest = (value) => createHash("sha256").update(JSON.stringify(value)).digest("hex");
const size = (items) => new Set(items).size;

function summarize(documents, findings) {
  const roots = (kind) => size(findings.filter((row) => row.kind === kind).map((row) => row.scope));
  const count = (kind) => findings.filter((row) => row.kind === kind).length;
  return {
    documents: documents.length,
    roots: size(documents.map((doc) => doc.scope)),
    lines: documents.reduce((count, doc) => count + doc.lines.length, 0),
    text: count("text"), depth: count("depth"), binary: count("binary"),
    any: size(findings.filter((row) => row.line).map((row) => [row.scope, row.file, row.line].join("\t"))),
    timeouts: count("stoppedEarly"), textRoots: roots("text"), missingRoots: roots("missing"),
    fallbackRoots: roots("fallback"), fallbacks: count("fallback"),
    patterns: size(findings.filter((row) => row.kind === "fallback").map((row) => row.pattern)),
  };
}

// Fingerprint the two complete rows. Counting lines or recording just their
// locations would let a second failure on a known bad line pass unnoticed.
function signature({ suite, scope, file, line, pointer, kind, ...detail }) {
  const site = line ?? pointer ?? detail.candidates?.[0]?.pointer ?? "-";
  return [suite, scope, file, site, kind, digest(detail)].join("\t");
}

export function compare(inputs, reference, kotlin, output) {
  const findings = [];
  const origins = new Map();
  for (const { field, rejected } of kotlin.staticFailures) {
    findings.push({ suite: "static", kind: "rejected", ...field, rejected });
    for (const pattern of rejected) {
      if (!origins.has(pattern)) origins.set(pattern, []);
      origins.get(pattern).push({ file: field.file, pointer: field.pointer });
    }
  }

  for (const [i, { suite, scope, file, lines }] of inputs.documents.entries()) {
    const doc = { suite, scope, file };
    const actual = kotlin.documents[i];
    const expected = reference.documents[i];
    if (lines.length !== actual.rows.length || lines.length !== expected.rows.length) {
      throw new Error("Incomplete results for " + file);
    }
    for (const pattern of actual.failed) {
      findings.push({ ...doc, kind: "fallback", pattern, candidates: origins.get(pattern) ?? [] });
    }
    const missing = new Set([...actual.missing, ...expected.missing]);
    if (missing.size) {
      const available = inputs.grammars.map((g) => g.scope).filter((name) => missing.has(name));
      findings.push({ ...doc, kind: "missing", available, kotlin: actual.missing, reference: expected.missing });
    }
    for (const [index, row] of actual.rows.entries()) {
      for (const kind of ["text", "binary", "depth", "stoppedEarly"]) {
        const a = row[kind];
        const b = expected.rows[index][kind];
        if (kind === "stoppedEarly" ? a.some(Boolean) || b.some(Boolean) : !isDeepStrictEqual(a, b)) {
          findings.push({ ...doc, kind, line: index + 1, source: lines[index], kotlin: a, reference: b });
        }
      }
    }
  }

  const summary = {};
  for (const [suite, docs] of Object.entries(Object.groupBy(inputs.documents, (doc) => doc.suite))) {
    summary[suite] = summarize(docs, findings.filter((row) => row.suite === suite));
  }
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
