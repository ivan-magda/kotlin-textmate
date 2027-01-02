# Contributing to KotlinTextMate

Start with the [module list](README.md#project-structure) to find the code you want to change.
For a parser change, check the [data flow](ARCHITECTURE.md#data-flow) and
[upstream baseline](docs/UPSTREAM.md) before choosing a test case.

## Development setup

Use JDK 17 and the Gradle wrapper from the repository root. Install the Android SDK platform
listed as `compileSdk` in the [version catalog](gradle/libs.versions.toml). Set `ANDROID_HOME`
or point `sdk.dir` in your local `local.properties` at the SDK.
The JVM tests use checked-in fixtures. You only need Node.js to check or regenerate upstream snapshots.

## Building and testing

Run the smallest test that exercises the change first. For example, to check the regex scanner:

```sh
./gradlew :core:test --tests 'dev.textmate.regex.JoniOnigScannerTest.simple keyword match'
./gradlew :core:test --tests 'dev.textmate.regex.JoniOnigScannerTest'
```

| Change | Command |
| --- | --- |
| Tokenizer or grammar | `./gradlew :core:test` |
| Core library and checks | `./gradlew :core:build` |
| Compose rendering | `./gradlew :compose-ui:testDebugUnitTest :compose-ui:testReleaseUnitTest` |
| Android demo | `./gradlew :sample-app:assembleDebug` |
| Static analysis for pull requests | `./gradlew detektAll detektMain detektTest` |
| All modules | `./gradlew build` |

Investigate unexpected output before changing a test expectation. For performance changes,
start with `./gradlew :benchmark:smokeBenchmark`. Use `./gradlew :benchmark:benchmark` for a full run.
When investigating a [CI regression](docs/BENCHMARK.md#ci-regression-check), compare the parent
and candidate on the same runner. The dashboard median gives historical context.

## Coding conventions

Use named locals and safe calls such as `?.let` when they make null handling easier to follow.
Explain non-obvious constraints in short comments. For mixed JSON representations, use a typed
field with a Gson adapter. See the [BooleanOrIntAdapter example](ARCHITECTURE.md#applyendpatternlast-as-int-with-booleanorintadapter).
For each new Gson-deserialized `Raw*` model, add an R8 keep rule in
[core](core/src/main/resources/META-INF/proguard/kotlin-textmate-core.pro) and mirror it in
[Compose](compose-ui/consumer-rules.pro). Check the minified app with `./gradlew :sample-app:assembleRelease`.

## Android compatibility

Core supports Android 6 (API 23) without core library desugaring. Compose and the sample app
require API 24. Check new Java collection calls against the oldest supported runtime.
For example, `Tokenizer` and `LineTokens` use `list.removeAt(list.lastIndex)` to pop a list.

Core defaults to Gson 2.14.0. An app can resolve a newer version.
[Gson 2.15.0 requires API 24](https://github.com/google/gson/blob/gson-parent-2.15.0/README.md#minimum-android-api-level)
even though the API 23 smoke test passed with it. Review Gson updates separately, check the
candidate's documented minimum and run this on an API 23 emulator or device:

```sh
./gradlew :core-android-test:connectedDebugAndroidTest
```

Keep the API 23-compatible default unless the maintainer changes the support target.
Flag security updates that require a higher minimum for a separate compatibility decision.

## Optional JDK 27 loader check

Keep Gradle on JDK 17. Set `JDK27_HOME` to a JDK 27 installation and run this on a system
with Bash, curl 7.83+ and shasum.

```sh
JDK27_HOME=/path/to/jdk-27 ./gradlew -I tools/check-jdk27/init.gradle :core:checkJdk27
```

The check downloads the [VS Code JavaScript grammar and regexp plist](https://github.com/microsoft/vscode/tree/2b340e82846db589c2575b1aee8aa9edb49c1479/extensions/javascript/syntaxes)
to `build/check-jdk27` and verifies their SHA-256 hashes on every run. To reuse a local copy,
set `TEXTMATE_CORPUS` to the directory containing `extensions/javascript/syntaxes`.

Each input runs in a fresh JVM with the defaults and again with
`--illegal-final-field-mutation=deny`. The output includes warnings and full exception chains.
These were the results for `java.version=27.0.1.1 Core=0.6.0-SNAPSHOT Gson=2.14.0`.
Core 0.5.1 gave the same results.

| Input | Default | First field denied |
| --- | --- | --- |
| Minimal JSON | OK with warning | `RawGrammar.scopeName` |
| JavaScript JSON | OK with warning | `RawGrammar.name` |
| JavaScript regexp plist | OK with warning | `RawGrammar.fileTypes` |
| `dark_vs.json` | OK with warning | `RawTheme.name` |

The check passes when default loads return the expected values and each strict load
reproduces its known failure. A different failure or a successful strict load fails the
check so the change can be reviewed. See [#82](https://github.com/ivan-magda/kotlin-textmate/issues/82).

## Adding grammars and themes

Keep one copy in [shared-assets](shared-assets/). Core test resources and sample app assets
add this directory with `srcDir`. Preserve the modules' default directories when changing the wiring.
Match filename case exactly, including `JSON.tmLanguage.json`, `JavaScript.tmLanguage.json`,
`kotlin.tmLanguage.json` and `markdown.tmLanguage.json`.

For a new grammar, follow the [grammar checklist](.claude/skills/adding-grammar/SKILL.md)
for corpus selection, generator registration and tests. For themes, check
[provenance and JSONC normalization](THIRD-PARTY-NOTICES.md) and inspect the actual theme rules
when diagnosing missing colors. [ThemeReader](core/src/main/kotlin/dev/textmate/theme/ThemeReader.kt)
reads modern `tokenColors`, legacy `settings` and editor foreground and background defaults.

## Token conformance and snapshots

Changes to tokenization, selectors or themes can affect text and packed tokens differently.
Run the [conformance checks](docs/UPSTREAM.md#token-conformance) for both formats.
Review any regenerated diff before accepting it. See [fixture coverage](docs/UPSTREAM.md#fixture-coverage)
when a test skips a grammar or misses a pattern.

## Public API and binary compatibility

After a public API change in core or Compose, run `./gradlew apiDump`, inspect the
[core](core/api/core.api) and [Compose](compose-ui/api/compose-ui.api) changes and commit
the affected dumps with the implementation. Run `./gradlew apiCheck` to reproduce CI's read-only check.

## Dependency updates

Use the [version catalog](gradle/libs.versions.toml) and follow the
[build plugin conventions](build-logic/README.md) for shared settings and publication metadata.
[Dependabot](.github/dependabot.yml) groups Maven Publish and kotlinx-benchmark separately.
Keep each plugin and its library on the same version. Check the candidate's Kotlin and Android
Gradle Plugin requirements before merging. Verify `:benchmark:compileKotlin` and both local
publications separately from unit tests using the [CI commands](.github/workflows/ci.yml).

## Submitting pull requests

Keep each commit focused. Check `git diff --cached` for unrelated files before committing.
Describe the behavior change and list the checks you ran. For a bug fix, include the input
that exposed the problem and the expected result.
