// From the repository root: node tools/compare-vscode/compare.mjs [--offline]
import { execFileSync } from "node:child_process";
import { copyFileSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { createRequire } from "node:module";
import { join, resolve } from "node:path";
import { parseArgs } from "node:util";
import { prepareInputs } from "./inputs.mjs";
import { compare } from "./report.mjs";

const here = import.meta.dirname;
const root = resolve(here, "../..");
const { values: options } = parseArgs({
  options: {
    offline: { type: "boolean", default: false },
    output: { type: "string", default: join(root, "build/compare-vscode/result") },
    checkout: { type: "string", default: root },
    targeted: { type: "string" },
  },
});
const output = resolve(options.output);
const cacheDir = resolve(process.env.TEXTMATE_CORPUS ?? join(root, "build/compare-vscode/cache"));
const offline = options.offline ? ["--offline"] : [];
const readJson = (path) => JSON.parse(readFileSync(path, "utf8"));

// Install from the existing lockfile without replacing the generator's node_modules.
async function prepareReference() {
  const dir = mkdtempSync(join(output, "reference-"));
  try {
    for (const file of ["package.json", "package-lock.json"]) {
      copyFileSync(join(here, "../generate-golden", file), join(dir, file));
    }
    execFileSync("npm", ["ci", "--ignore-scripts", "--no-audit", "--no-fund", ...offline], {
      cwd: dir, stdio: "inherit",
    });
    const require = createRequire(join(dir, "package.json"));
    const tm = require("vscode-textmate");
    const onig = require("vscode-oniguruma");
    console.log("vscode-textmate", require("vscode-textmate/package.json").version,
      "vscode-oniguruma", require("vscode-oniguruma/package.json").version);
    await onig.loadWASM(readFileSync(require.resolve("vscode-oniguruma/release/onig.wasm")));
    return { tm, onig };
  } finally {
    rmSync(dir, { recursive: true });
  }
}

async function tokenize({ scope, lines, injections }, pool, tm, onig) {
  const missing = new Set();
  const registry = new tm.Registry({
    onigLib: Promise.resolve({
      createOnigScanner: (patterns) => new onig.OnigScanner(patterns),
      createOnigString: (text) => new onig.OnigString(text),
    }),
    loadGrammar: async (name) => {
      if (!pool.has(name)) missing.add(name);
      return pool.get(name);
    },
    getInjections: (name) => name === scope ? injections : undefined,
  });
  try {
    const grammar = await registry.loadGrammarWithConfiguration(scope, 7, {});
    let textStack = null;
    let binaryStack = null;
    const rows = lines.map((line) => {
      const text = grammar.tokenizeLine(line, textStack);
      const binary = grammar.tokenizeLine2(line, binaryStack);
      textStack = text.ruleStack;
      binaryStack = binary.ruleStack;
      return {
        text: text.tokens,
        binary: Array.from(binary.tokens, (word, i) => i % 2 ? word & 0x7fff : word),
        depth: [textStack.depth, binaryStack.depth],
        stoppedEarly: [text.stoppedEarly, binary.stoppedEarly],
      };
    });
    return { rows, missing: [...missing].sort() };
  } finally {
    registry.dispose();
  }
}

// Keep the origin of each static field, including fields inside captures, inline
// injections and the XML grammar. Kotlin applies the actual rule normalization.
function fieldsOf({ raw, path: file, scope }) {
  const fields = [];
  function visit(node, path) {
    for (const [key, value] of Object.entries(node)) {
      const pointer = path + "/" + key.replaceAll("~", "~0").replaceAll("/", "~1");
      if (value && typeof value === "object") visit(value, pointer);
      if (typeof value === "string" && ["match", "begin", "end", "while"].includes(key)) {
        fields.push({ scope, file, pointer, source: value });
      }
    }
  }
  visit(raw, "");
  return fields;
}

mkdirSync(output, { recursive: true });
const { tm, onig } = await prepareReference();
const { grammars, documents } = await prepareInputs({
  cacheDir, offline: options.offline, parseRawGrammar: tm.parseRawGrammar,
});
const pool = new Map(grammars.map(({ scope, raw }) => [scope, raw]));
documents.push(...readJson(join(here, "targeted.json")));
if (options.targeted) {
  for (const doc of readJson(options.targeted)) documents.push({ ...doc, suite: "extra" });
}
for (const { scope, injections = [] } of documents) {
  for (const name of [scope, ...injections]) {
    if (!pool.has(name)) throw new Error(`No grammar for ${name}`);
  }
}
const inputs = {
  cacheDir, grammars: grammars.map(({ path, scope }) => ({ path, scope })),
  documents, fields: grammars.flatMap(fieldsOf),
};
writeFileSync(join(output, "inputs.json"), JSON.stringify(inputs));

const reference = { documents: [] };
for (const doc of documents) reference.documents.push(await tokenize(doc, pool, tm, onig));
writeFileSync(join(output, "reference.json"), JSON.stringify(reference));

execFileSync("./gradlew", [
  ":core:compareVSCode", ...offline, "--max-workers=2", "--init-script", join(here, "init.gradle"),
  "-PcomparisonSources=" + join(here, "kotlin"), "-PcomparisonOutput=" + output,
], { cwd: options.checkout, stdio: "inherit" });
const kotlin = readJson(join(output, "kotlin.json"));
console.log("Kotlin JVM", kotlin.java);
if (!compare(inputs, reference, kotlin, output)) process.exitCode = 1;
