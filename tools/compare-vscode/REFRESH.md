# Refreshing inputs

The comparison reads [manifest.json](manifest.json). The two commit IDs pin VS Code and
KotlinTextMate v0.5.0. Every path has a Git blob ID. Each run checks those IDs against
the original bytes before decoding the files, including files already in the cache.
Only missing files are downloaded. The local Kotlin grammar is used when its blob matches.
A missing file in offline mode or an unexpected blob stops the run. For a corrupt file,
move it aside and rerun online.

To reproduce the manifest, run this from the repository root with GitHub CLI access.

```sh
node tools/compare-vscode/refresh.mjs \
  2b340e82846db589c2575b1aee8aa9edb49c1479 \
  fb3deb40e75b90800b4da2a95834e9cf4b9fcdf1
```

For an intentional update, replace the corresponding full commit ID. Review added,
removed and changed paths and blob IDs. Use a fresh `TEXTMATE_CORPUS` directory for
the new revision. Check the mapping and comparison results before updating expectations.
Keep the historical inputs available when comparing a candidate with an earlier baseline.

- Set A uses [samples.json](samples.json) for 39 scope names and a single line `x`
  for the other 46. The 85 roots cover 116 lines.
- Set B uses [roots.json](roots.json) to map each fixture's case-sensitive last
  filename component, or its entire name without a dot. The 109 files cover
  57 roots and 3,451 lines. A final separator adds an empty last line.

The cache stays outside shipped artifacts. [Issue #75](https://github.com/ivan-magda/kotlin-textmate/issues/75)
records the original inputs and counts.
