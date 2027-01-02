# Compare KotlinTextMate with vscode-textmate

From the repository root, with Node.js 24, npm and the [development setup](../../CONTRIBUTING.md#development-setup), run

```sh
node tools/compare-vscode/compare.mjs
```

The first run downloads missing inputs into `build/compare-vscode/cache`, checks
every Git blob ID and runs both engines. It installs the [locked packages](../generate-golden/package-lock.json)
in a temporary directory using `npm ci --ignore-scripts`. The Gradle init script adds
the Kotlin runner to core's test sources only for this invocation. No external
grammars, fixtures or results go into shipped artifacts.

On subsequent runs, append `--offline` to require cached inputs, npm packages
and Gradle dependencies. Set `TEXTMATE_CORPUS` to keep the corpus outside
`build/` or share it between worktrees. [Refreshing inputs](REFRESH.md) covers
the revisions, file selection, mappings and how to update the manifest.

## What the results mean

These counts match [expected.tsv](expected.tsv) with JDK 17, Joni 2.2.12, JCodings 1.0.67,
vscode-textmate 9.3.2 and vscode-oniguruma 2.0.1. Each difference column counts
lines. The Any column counts a line once per document even when several fields
differ or two documents share a filename.

| Suite | Documents | Lines | Text | Depth | Binary | Any |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| A, one sample per grammar | 85 | 116 | 12 | 5 | 7 | 12 |
| B, VS Code fixtures | 109 | 3,451 | 76 | 33 | 34 | 76 |
| [Targeted cases](targeted.json) | 27 | 70 | 29 | 15 | 7 | 30 |

Each document starts with a fresh backend and registry. Both engines look up
includes in the same pool of 85 grammars by scope. External injections are off
in A and B. Only targeted documents with an explicit `injections` list enable
them, for example the Markdown math case. The suites compare the two tokenizers
under these conditions. An editor can use different language mappings or injections.

Text and binary runs carry independent state across lines. Text comparisons cover
every scope and both UTF-16 offsets, including ends that extend into a synthetic
newline. Binary comparisons use initial language ID 7 and clear default colors
with `& 0x7fff` on reference metadata words only. Each depth pair gives the
outgoing text and binary depths. Equal depths can hide different states, so also
inspect subsequent lines. Any `stoppedEarly` result fails the run.

## Reading a report

Outputs go under `build/compare-vscode/result`. Use `--output DIR` to keep
separate runs. The main file is `report.json`, with a summary and findings
identified by suite, root scope and file.

- `text`, `depth`, `binary` and `stoppedEarly` show the one-based line number,
  source and results on both engines. To see surrounding lines, use the same
  document index in `inputs.json`, `reference.json` and `kotlin.json`.
- `fallback` records a static expression rejected during tokenization with
  candidate file paths and JSON pointers. Several grammars can contain the same
  expression. Variants of an anchor can fail independently. Set A has 45 failures
  in 17 roots, representing 24 distinct compiled strings.
- `missing` lists unresolved external scopes separately for each engine. The
  loaders can attempt different lookups. Check `available` before attributing
  a difference to a missing grammar. All the recorded misses are outside the
  pool, including `text.html.php.blade`.
- `rejected` reports a separate scan of all static `match`, `begin`, `end` and
  `while` fields. It uses core's `RegExpSource` normalization and checks all
  anchor variants, skipping `end` and `while` fields with backreferences.
  The scan rejects 50 fields in 18 files, comprising 34 distinct source expressions.
  Some remain dormant on these samples. Compilation success also cannot establish
  that a rule matches correctly.

## Reviewing changes

Compare two builds with separate output directories and the same corpus.
`--checkout DIR` runs the Kotlin side in a different checkout containing
the internal failure diagnostics. For extra documents, `--targeted FILE`
appends a JSON array in the [targeted format](targeted.json) as suite `extra`.
These ad hoc comparisons appear in the report and stay outside the expectations.
See the [YAML checks](YAML.md) for an example with multiple grammar versions.

A new or changed finding fails the command even if totals stay flat. The report
marks new or changed findings with `status: "new"` and lists `added` and
`removed` signatures separately. [expected.tsv](expected.tsv)
records the suite, scope, file, line or rule pointer, kind and a SHA-256 digest
of the details. A change on a known failing line removes the old signature and
adds a new one. A removed failure alone can be an improvement. Check the original
source, both token streams, following lines, missing scopes and any affected
rules in the two reports before accepting it.

For unchanged inputs, update expectations only after verifying an improvement.
Check each addition against its previous finding. Leave any new regression visible.
After review, copy the accepted signatures and rerun the check.

```sh
diff -u tools/compare-vscode/expected.tsv build/compare-vscode/result/actual.tsv
cp build/compare-vscode/result/actual.tsv tools/compare-vscode/expected.tsv
node tools/compare-vscode/compare.mjs --offline
```

Add small regressions to the normal tests for confirmed fixes, run
`./gradlew :core:test` and [check the golden snapshots](../../docs/UPSTREAM.md#token-conformance).

To test report counting without the corpus, run `node --test tools/compare-vscode/report.test.mjs`.
