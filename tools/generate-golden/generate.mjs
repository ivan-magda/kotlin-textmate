// Generates golden tokenization snapshots from the canonical vscode-textmate.
// Requires Node.js >= 21.2 (for import.meta.dirname).
// Run npm ci, then npm run check to verify or npm run generate to update.

import { readFileSync, writeFileSync, mkdirSync, readdirSync } from "fs";
import { createRequire } from "module";
import { join, relative } from "path";
const require = createRequire(import.meta.url);
const vsctm = require("vscode-textmate");
const oniguruma = require("vscode-oniguruma");
const generatedWith = `vscode-textmate@${require("vscode-textmate/package.json").version}`;
const checkOnly = process.argv.includes("--check");
const wasmBin = readFileSync(
  require.resolve("vscode-oniguruma/release/onig.wasm"),
);
await oniguruma.loadWASM(wasmBin.buffer);

const onigLib = Promise.resolve({
  createOnigScanner: (patterns) => new oniguruma.OnigScanner(patterns),
  createOnigString: (s) => new oniguruma.OnigString(s),
});

const ROOT = join(import.meta.dirname, "..", "..");
const GRAMMARS_DIR = join(ROOT, "shared-assets", "grammars");
const CORPUS_DIR = join(import.meta.dirname, "corpus");
const OUTPUT_DIR = join(
  ROOT,
  "core",
  "src",
  "test",
  "resources",
  "conformance",
  "golden",
);

// Grammar config: directory name in corpus/ -> grammar file + scope name
const GRAMMARS = {
  json: { file: "JSON.tmLanguage.json", scope: "source.json" },
  kotlin: { file: "kotlin.tmLanguage.json", scope: "source.kotlin" },
  markdown: { file: "markdown.tmLanguage.json", scope: "text.html.markdown" },
  javascript: { file: "JavaScript.tmLanguage.json", scope: "source.js" },
};

function tokenizeFile(grammar, sourceText) {
  const lines = sourceText.split("\n");
  let ruleStack = vsctm.INITIAL;
  const result = [];

  for (const line of lines) {
    const r = grammar.tokenizeLine(line, ruleStack);
    const tokens = r.tokens.map((t) => ({
      value: line.substring(t.startIndex, t.endIndex),
      scopes: t.scopes,
    }));
    result.push({ line, tokens });
    ruleStack = r.ruleStack;
  }
  return result;
}

function readTheme(name) {
  const read = (part) => {
    const path = join(ROOT, "shared-assets", "themes", `${name}_${part}.json`);
    return JSON.parse(readFileSync(path, "utf8"));
  };
  const base = read("vs");
  const overlay = read("plus");
  // vscode-textmate expects one ordered settings array, including editor defaults.
  const defaults = {
    foreground: base.colors["editor.foreground"],
    background: base.colors["editor.background"],
  };
  return {
    settings: [{ settings: defaults }, ...base.tokenColors, ...overlay.tokenColors],
  };
}

function binaryLines(grammar, lines) {
  let state = vsctm.INITIAL;
  return lines.map(({ line }) => {
    const result = grammar.tokenizeLine2(line, state);
    state = result.ruleStack;
    // Kotlin IntArray uses the same 32 bits as Uint32Array, with signed values.
    return Array.from(result.tokens, (word) => word | 0);
  });
}

// Match the Kotlin tests: a grammar can only resolve its own rules. Reusing a
// registry would let Markdown pick up e.g. JSON from a previous corpus.
function createRegistry(theme) {
  return new vsctm.Registry({ onigLib, theme, loadGrammar: () => null });
}

const languageId = 7;
const binary = ["plain", "dark", "light"].map((name) => ({
  name,
  theme: name === "plain" ? undefined : readTheme(name),
  files: {},
}));

function snapshotFile(filename, json) {
  const path = join(OUTPUT_DIR, filename);
  const content = json + "\n";
  if (checkOnly) {
    if (readFileSync(path, "utf8") !== content) {
      throw new Error(`${relative(ROOT, path)} differs from ${generatedWith}. Run npm run generate and review the diff.`);
    }
  } else {
    writeFileSync(path, content);
  }
}

if (!checkOnly) mkdirSync(OUTPUT_DIR, { recursive: true });

for (const [lang, config] of Object.entries(GRAMMARS)) {
  const grammarPath = join(GRAMMARS_DIR, config.file);
  const grammarContent = readFileSync(grammarPath, "utf8");
  const rawGrammar = vsctm.parseRawGrammar(grammarContent, grammarPath);

  const registry = createRegistry();
  const grammar = await registry.addGrammar(rawGrammar);
  const corpusDir = join(CORPUS_DIR, lang);
  const corpusFiles = readdirSync(corpusDir).filter((f) => !f.startsWith(".")).sort();

  const files = [];
  let totalLines = 0;
  let totalTokens = 0;

  for (const corpusFile of corpusFiles) {
    const sourceText = readFileSync(join(corpusDir, corpusFile), "utf8");
    const lines = tokenizeFile(grammar, sourceText);
    files.push({ source: `${lang}/${corpusFile}`, lines });
    totalLines += lines.length;
    totalTokens += lines.reduce((sum, l) => sum + l.tokens.length, 0);
  }

  for (const target of binary) {
    const binaryRegistry = createRegistry(target.theme);
    const binaryGrammar = await binaryRegistry.addGrammar(rawGrammar, [], languageId);
    target.colorMap ??= Array.from(binaryRegistry.getColorMap(), (color) => color ?? "");
    for (const { source, lines } of files) {
      target.files[source] = binaryLines(binaryGrammar, lines);
    }
    binaryRegistry.dispose();
  }

  const snapshot = {
    grammar: `grammars/${config.file}`,
    generatedWith,
    files,
  };

  snapshotFile(`${lang}.snapshot.json`, JSON.stringify(snapshot, null, 2));
  console.log(
    `${lang}: ${corpusFiles.length} files, ${totalLines} lines, ${totalTokens} tokens`,
  );
  registry.dispose();
}

for (const { name, colorMap, files } of binary) {
  const snapshot = { generatedWith, languageId, colorMap, files };
  // Keep each line's start/metadata pairs together in the diff.
  const json = JSON.stringify(snapshot, null, 2).replace(
    /\[\s*-?\d[\d,\s-]*\]/g,
    (array) => array.replace(/\s/g, ""),
  );
  snapshotFile(`binary-${name}.json`, json);
  console.log(`binary (${name}): ${Object.keys(files).length} files`);
}

console.log(checkOnly ? `Snapshots match ${generatedWith}.` : `Review the changes in ${relative(ROOT, OUTPUT_DIR)}.`);
