# Upstream baseline

KotlinTextMate is a port of [vscode-textmate](https://github.com/microsoft/vscode-textmate).
This file records which upstream revision the port currently tracks, so that future
ports of new behavior have a known diff base.

| Field | Value |
|---|---|
| Package | `vscode-textmate` |
| Version | `9.3.2` |
| Commit | [`25b68dad91920b1ed79d357534b8c4582f62d80d`](https://github.com/microsoft/vscode-textmate/commit/25b68dad91920b1ed79d357534b8c4582f62d80d) (tag `v9.3.2`) |

When porting newer upstream behavior, bump the version/commit above and note the
change in the relevant `ARCHITECTURE.md` file-mapping row.

## Token conformance

`./gradlew :core:test --tests 'dev.textmate.conformance.*'` runs offline against
[checked-in snapshots](../core/src/test/resources/conformance/golden). Text and binary tests
share the same source lines. The generator carries the rule stack between lines and resets it
for each file. Binary rows contain alternating UTF-16 start offsets and signed 32-bit metadata
words. The initial language ID is 7.

- `BinaryStyleTest` checks the existing scope-based highlighter against the colors and font
  styles decoded from the upstream Dark+ and Light+ snapshots.
- `BinaryTokenizationGoldenTest` compares pairs without a theme. The port leaves color IDs
  unset. This test clears only the upstream default foreground and background IDs.
- `ThemedBinaryGoldenTest` compares every packed word and the entire palette with Dark+ and
  Light+. All three test classes run in the ordinary JVM test source set, independent of the
  API dump. Theme IDs may differ from upstream when a background ID would exceed 255.
  See [palette limits](../ARCHITECTURE.md#theme-resolution).

CI checks that the snapshots match the locked npm packages without rewriting files.
To reproduce that check with Node.js 24, run:

```bash
cd tools/generate-golden
npm ci --ignore-scripts
npm run check
```

For an intentional update, run `npm run generate` in that directory, inspect the diff and
rerun both checks. Investigate mismatches before changing the expected output.

## Fixture coverage

The [generator](../tools/generate-golden/generate.mjs) loads upstream packages with
`createRequire(import.meta.url)`. Its loader returns no external grammars. Check which fixture a test
uses before diagnosing missing scopes. The [First Mate JavaScript fixture](../core/src/test/resources/conformance/first-mate/fixtures/javascript.json)
includes `source.js.regexp` from a separate grammar. The [snapshot grammar](../shared-assets/grammars/JavaScript.tmLanguage.json)
does not use that external include.

- [GrammarTest](../core/src/test/kotlin/dev/textmate/grammar/GrammarTest.kt) exercises
  `BeginWhileRule` with Markdown raw blocks indented by four spaces and exits on unindented text.
- [SentinelPatternTest](../core/src/test/kotlin/dev/textmate/conformance/SentinelPatternTest.kt)
  uses representative lines to reach nested patterns because compilation is lazy. It checks the exact rejected
  patterns on those paths, including resolved anchor variants. An empty line alone can miss unsupported patterns.
- [FirstMateConformanceTest](../core/src/test/kotlin/dev/textmate/conformance/FirstMateConformanceTest.kt)
  uses the fixture's grammar list as a resolution pool. When a case is skipped, check how
  `canRun()` resolves the target by `grammarPath` or `grammarScopeName`.

If you use a local `vscode-textmate/` checkout, verify its remote and revision against the
[baseline](#upstream-baseline). The snapshot checks use the locked npm packages.

## Comparing VS Code grammars

To compare both tokenizers on 85 grammars, 109 colorization fixtures and a
separate set of targeted documents, run this from the repository root with
Node.js 24, npm and the [development setup](../CONTRIBUTING.md#development-setup).

```sh
node tools/compare-vscode/compare.mjs
```

The [comparison guide](../tools/compare-vscode/README.md) explains offline
reruns, input pins and how to review changes. The regular build and golden
snapshot checks use no part of this external corpus.
