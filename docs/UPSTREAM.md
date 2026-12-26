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
- When the core API dump includes `tokenizeLine2`, Gradle also compiles the tests in
  `src/binaryTest`. Without a theme, the port leaves color IDs unset. This test clears only
  upstream's default foreground and background IDs before comparing the arrays.
- When `getColorMap` is available too, `src/themedBinaryTest` compares the entire palette
  and every word of both themed outputs. Once both APIs land, move these tests to
  `core/src/test/kotlin` and remove the temporary source selection in `core/build.gradle.kts`.

CI checks that the snapshots match the locked npm packages without rewriting files.
To reproduce that check with Node.js 24, run:

```bash
cd tools/generate-golden
npm ci --ignore-scripts
npm run check
```

For an intentional update, run `npm run generate` in that directory, inspect the diff and
rerun both checks. Investigate mismatches before changing the expected output.
