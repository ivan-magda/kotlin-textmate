// Regenerate the blob manifest from Git trees, never from downloaded file contents.
import { execFileSync } from "node:child_process";
import { writeFileSync } from "node:fs";

const [vscode, kotlin] = process.argv.slice(2);

function blobs(repo, sha, pattern) {
  if (!/^[0-9a-f]{40}$/.test(sha)) throw new Error(`Expected full commit SHA for ${repo}`);
  const response = execFileSync("gh", ["api", `repos/${repo}/git/trees/${sha}?recursive=1`], {
    maxBuffer: 32 * 1024 * 1024,
  });
  const { tree, truncated } = JSON.parse(response);
  if (truncated) throw new Error(`Incomplete tree for ${repo}`);
  return tree.filter(entry => entry.type === "blob" && pattern.test(entry.path));
}

const extensions = blobs("microsoft/vscode", vscode, /^extensions\//);
const grammars = extensions.filter(entry => /^extensions\/[^/]+\/syntaxes\/[^/]+\.tmLanguage(?:\.json)?$/.test(entry.path));
const fixtures = extensions.filter(entry => /^extensions\/vscode-colorize-tests\/test\/colorize-fixtures\/[^/]+$/.test(entry.path));
const sample = blobs("ivan-magda/kotlin-textmate", kotlin, /^shared-assets\/grammars\/kotlin\.tmLanguage\.json$/);
if (!grammars.length || !fixtures.length || sample.length !== 1) throw new Error("Missing input set");

const ids = entries => Object.fromEntries(entries.map(({ path, sha }) => [path, sha]));
const manifest = { vscode, kotlin, grammars: ids([...grammars, ...sample]), fixtures: ids(fixtures) };
writeFileSync(new URL("manifest.json", import.meta.url), JSON.stringify(manifest, null, 2) + "\n");
