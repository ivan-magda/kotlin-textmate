import { createHash } from "node:crypto";
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { basename, dirname, join } from "node:path";
import manifest from "./manifest.json" with { type: "json" };
import roots from "./roots.json" with { type: "json" };
import samples from "./samples.json" with { type: "json" };

function blobId(bytes) {
  return createHash("sha1").update(`blob ${bytes.length}\0`).update(bytes).digest("hex");
}

async function download(path, expected) {
  const isKotlin = path.startsWith("shared-assets/");
  if (isKotlin) {
    const local = new URL("../../" + path, import.meta.url);
    if (existsSync(local)) {
      const bytes = readFileSync(local);
      if (blobId(bytes) === expected) return bytes;
    }
  }
  const source = isKotlin
    ? `ivan-magda/kotlin-textmate/${manifest.kotlin}`
    : `microsoft/vscode/${manifest.vscode}`;
  const url = `https://raw.githubusercontent.com/${source}/${path.split("/").map(encodeURIComponent).join("/")}`;
  const response = await fetch(url);
  if (!response.ok) throw new Error(`${url} returned HTTP ${response.status}`);
  return Buffer.from(await response.arrayBuffer());
}

export async function prepareInputs({ cacheDir, offline, parseRawGrammar }) {
  const files = Object.entries({ ...manifest.grammars, ...manifest.fixtures });
  const contents = new Map();
  async function load([path, expected]) {
    const cached = join(cacheDir, path);
    const found = existsSync(cached);
    if (!found && offline) throw new Error(`Missing offline input: ${cached}`);
    const bytes = found ? readFileSync(cached) : await download(path, expected);
    const actual = blobId(bytes);
    if (actual !== expected) throw new Error(`${cached} has Git blob ${actual}, expected ${expected}`);
    if (!found) {
      mkdirSync(dirname(cached), { recursive: true });
      writeFileSync(cached, bytes);
    }
    contents.set(path, bytes.toString("utf8"));
  }
  // Bound concurrent downloads. Build both document lists in manifest order.
  for (let i = 0; i < files.length; i += 8) {
    await Promise.all(files.slice(i, i + 8).map(load));
  }

  const grammars = Object.keys(manifest.grammars).map(path => {
    const raw = parseRawGrammar(contents.get(path), path);
    return { path, scope: raw.scopeName, raw };
  });
  const scopes = new Set(grammars.map(({ scope }) => scope));
  if (scopes.size !== grammars.length) throw new Error("Duplicate scope names in grammar pool");
  for (const scope of Object.keys(samples)) {
    if (!scopes.has(scope)) throw new Error(`No grammar for sample ${scope}`);
  }
  const documents = grammars.map(({ path, scope }) => ({
    suite: "A", scope, file: path, lines: samples[scope] ?? ["x"],
  }));
  for (const path of Object.keys(manifest.fixtures)) {
    const file = basename(path);
    const scope = roots[file.split(".").at(-1)];
    if (!scopes.has(scope)) throw new Error(`Missing root mapping or grammar for ${file}`);
    // Preserve a final empty line. Never trim a BOM or other input character.
    const lines = contents.get(path).split(/\r\n|\r|\n/);
    documents.push({ suite: "B", scope, file, lines });
  }
  return { grammars, documents };
}
