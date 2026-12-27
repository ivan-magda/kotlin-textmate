![Hero](docs/images/kotlin-textmate-hero.png)

[![Maven Central](https://img.shields.io/maven-central/v/io.github.ivan-magda/kotlin-textmate-core?label=Maven%20Central)](https://central.sonatype.com/artifact/io.github.ivan-magda/kotlin-textmate-core)
[![CI](https://github.com/ivan-magda/kotlin-textmate/actions/workflows/ci.yml/badge.svg)](https://github.com/ivan-magda/kotlin-textmate/actions/workflows/ci.yml)
[![Benchmark](https://github.com/ivan-magda/kotlin-textmate/actions/workflows/benchmark.yml/badge.svg)](https://github.com/ivan-magda/kotlin-textmate/actions/workflows/benchmark.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A Kotlin/JVM port of [vscode-textmate](https://github.com/microsoft/vscode-textmate) — TextMate grammar tokenizer for syntax highlighting on Android and JVM.

## Why

Existing TextMate engines for the JVM are either abandoned or tied to specific ecosystems.
[codroid-textmate](https://github.com/haodong404/codroid-textmate) has been dormant since 2022.
[tm4e](https://github.com/eclipse-tm4e/tm4e) targets Eclipse and requires Java 21.
Neither provides a Compose UI layer.

The alternative is [Highlights](https://github.com/SnipMeDev/Highlights), which uses hand-written regex and supports 17 languages.

TextMate grammars — the same format VS Code uses — cover 600+ languages and are actively maintained.
KotlinTextMate ports vscode-textmate to Kotlin with Compose integration and published conformance tests and benchmarks.

## Features

- Loads standard TextMate grammars in JSON (`.tmLanguage.json`) and XML plist (`.tmLanguage`, `.plist`) formats — the same formats VS Code uses
- VS Code JSON theme support (Dark+, Light+, or any `tokenColors`-based theme)
- Jetpack Compose `CodeBlock` composable with `AnnotatedString` output
- [Joni](https://github.com/jruby/joni) (Java Oniguruma) regex engine with graceful fallback for unsupported patterns
- Line-by-line tokenization with persistent state across lines

## Install

Both artifacts are on Maven Central. Compose requires Android 7.0 (API 24).
For Android 6.0 (API 23), use core on its own. CI tests it without core library desugaring.
If your app also depends on Gson, check the resolved version. [Gson 2.15 and newer require API 24](https://github.com/google/gson/blob/gson-parent-2.15.0/README.md#minimum-android-api-level).

```kotlin
repositories {
    mavenCentral()
}

dependencies {
    // Android + Jetpack Compose (pulls in `core` transitively)
    implementation("io.github.ivan-magda:kotlin-textmate-compose:0.4.1")

    // Tokenizer only, for JVM or Android without Compose
    implementation("io.github.ivan-magda:kotlin-textmate-core:0.4.1")
}
```

## Quick start

```kotlin
// Load a JSON grammar
val rawGrammar = assets.open("grammars/kotlin.tmLanguage.json")
    .use { GrammarReader.readGrammar(it) }
val grammar = Grammar(rawGrammar.scopeName, rawGrammar, JoniOnigLib())

// Load a theme (base + overlay, same as VS Code)
val theme = assets.open("themes/dark_vs.json").use { base ->
    assets.open("themes/dark_plus.json").use { overlay ->
        ThemeReader.readTheme(base, overlay)
    }
}

// Render in Compose
CodeBlock(
    code = sourceCode,
    grammar = grammar,
    theme = theme,
)
```

For XML plist grammars, use `GrammarReader.readGrammarFromPlist(...)`.

For custom rendering without `CodeBlock`:

```kotlin
val highlighted = rememberHighlightedCode(code, grammar, theme)
Text(text = highlighted)
```

Or tokenize directly:

```kotlin
var state: StateStack? = null
for (line in code.lines()) {
    val result = grammar.tokenizeLine(line, state)
    state = result.ruleStack
    for (token in result.tokens) {
        val style = theme.match(token.scopes)
        // style.foreground (ARGB), style.fontStyle
    }
}
```

## Packed tokens for editors

Use `tokenizeLine` when you need the original scopes. Use `tokenizeLine2` when
your renderer consumes styled spans.

Pass one line without its line separator. Each pair in the returned `IntArray` contains
a UTF-16 start offset and a 32-bit word. The next start or the original line length
gives the end. A single span can cover several tokens with the same attributes.
You can use these offsets directly with Kotlin and Java strings, including after emoji.

### Kotlin

Given the grammar and theme from the quick start, keep the configuration across lines.

```kotlin
import dev.textmate.grammar.EncodedTokenAttributes
import dev.textmate.grammar.TokenMetadataConfig
import dev.textmate.grammar.tokenize.StateStack
import dev.textmate.theme.FontStyle
import kotlin.time.Duration.Companion.milliseconds

val config = TokenMetadataConfig(initialLanguageId = 7).withTheme(theme)
var state: StateStack? = null
for (line in listOf("/* comment", "still a comment */ val x = 1")) {
    val result = grammar.tokenizeLine2(line, state, config, 2000.milliseconds)
    if (result.stoppedEarly) break // Retry this line before continuing an exact parse.
    state = result.ruleStack
    val pairs = result.tokens
    for (i in pairs.indices step 2) {
        val from = pairs[i]
        val to = pairs.getOrElse(i + 2) { line.length }
        val word = EncodedTokenAttributes(pairs[i + 1])
        val color = theme.getColor(word.foreground)
        val bold = word.fontStyle.contains(FontStyle.BOLD)
        println("${line.substring(from, to)} ${word.languageId} ${word.tokenType} $color bold=$bold")
    }
}
```

### Java

The Java overload accepts a time limit in milliseconds. Use the static decoders
to read the signed word without duplicating bit masks.

```java
import dev.textmate.grammar.EncodedTokenAttributes;
import dev.textmate.grammar.Grammar;
import dev.textmate.grammar.TokenMetadataConfig;
import dev.textmate.grammar.TokenizeLineResult2;
import dev.textmate.grammar.tokenize.StateStack;
import dev.textmate.theme.FontStyle;
import dev.textmate.theme.Theme;

static void highlight(Grammar grammar, Theme theme) {
    TokenMetadataConfig config = new TokenMetadataConfig(7).withTheme(theme);
    StateStack state = null;
    for (String line : new String[]{"/* comment", "still a comment */ val x = 1"}) {
        TokenizeLineResult2 result = grammar.tokenizeLine2(line, state, config, 2000L);
        if (result.getStoppedEarly()) break;
        state = result.getRuleStack();
        int[] pairs = result.getTokens();
        for (int i = 0; i < pairs.length; i += 2) {
            int end = i + 2 < pairs.length ? pairs[i + 2] : line.length();
            int word = pairs[i + 1];
            String color = theme.getColor(EncodedTokenAttributes.getForeground(word));
            boolean bold = EncodedTokenAttributes.hasFontStyle(word, FontStyle.BOLD);
            System.out.printf("%s %d %s %s bold=%b%n", line.substring(pairs[i], end),
                EncodedTokenAttributes.getLanguageId(word),
                EncodedTokenAttributes.getTokenType(word), color, bold);
        }
    }
}
```

- **Themes.** Call `config.withTheme(otherTheme)` to get a new configuration. Use
  the matching theme's `getColorMap()` for each batch. Refresh all saved spans on a
  theme change, even when syntax states compare equal. You can reuse the same grammar
  and syntax states. Slot 0 means no color. Without a theme both color IDs are 0.
  Palette strings use CSS hex notation with alpha last (`#RGB`, `#RGBA`, `#RRGGBB`,
  `#RRGGBBAA`). For example, `#FF000080` corresponds to Android ARGB `0x80FF0000`.
- **Languages.** You choose the IDs (0–255). For embedded languages, map scope prefixes
  to IDs with `embeddedLanguages`. Register the embedded grammar separately.
  In `tokenTypes`, the last matching selector in iteration order wins.
- **Limits.** Omit the limit for unlimited matching. Zero skips matching and a negative
  value is invalid. Both formats cover the remaining text on timeout. The returned
  state describes the cutoff. Keep the previous input state for a retry.
- **Migration.** Pass the returned `StateStack` to the next line. The tokenizer clears
  transient positions itself. Remove calls to the old `StateStackImpl.reset()`.

## Project structure

| Module         | Description                                                           |
| -------------- | --------------------------------------------------------------------- |
| **core**       | Grammar parsing, rule compilation, tokenizer, theme engine (pure JVM) |
| **core-android-test** | Android 6 smoke test for grammar loading, tokenization and themes |
| **compose-ui** | `CodeBlock` composable, `CodeHighlighter`, `AnnotatedString` bridge   |
| **sample-app** | Android demo app — 3 languages, 2 themes, soft wrap toggle            |
| **benchmark**  | JMH performance benchmarks via kotlinx-benchmark                      |

For setup, tests and pull requests, see [Contributing](CONTRIBUTING.md).

## Benchmarks

| Grammar    | Lines/sec | ms per 1k lines |
| ---------- | --------- | --------------- |
| Kotlin     | 79,300    | 12.6            |
| JSON       | 457,600   | 2.2             |
| Markdown   | 95,700    | 10.4            |
| JavaScript | 10,300    | 97.1            |

Competitive with [vscode-textmate](https://github.com/microsoft/vscode-textmate) (~5.6–18.3k lines/sec on jQuery) and [syntect](https://github.com/trishume/syntect) (~13k). Details and methodology in [BENCHMARK.md](docs/BENCHMARK.md).

## Known limitations

- **Packed colors.** Foreground IDs fit in nine bits and backgrounds in eight. A color
  beyond the available range inherits the enclosing color in packed output. Use
  `Theme.match(scopes)` for full ARGB values in very large themes.
- **Upstream coverage.** The packed API does not emit variable font information or
  compute balanced-bracket selectors.
- **Joni regex limitation.** Backreferences inside lookbehind assertions (e.g., `(?<=_\1)`) cannot compile in Joni. Such patterns fall back to a never-matching sentinel `(?!)`. Tracked in [#9](https://github.com/ivan-magda/kotlin-textmate/issues/9).
- **JVM/Android only.** The regex layer uses Joni (Java Oniguruma). iOS/Desktop would require a `expect`/`actual` abstraction with a native Oniguruma binding.
- **No incremental tokenization.** There is no built-in line-level state cache for partial re-tokenization. The bundled `CodeHighlighter` retokenizes the entire file on every call. Consumers can implement their own caching on top of `Grammar.tokenizeLine()`'s `prevState` parameter.
- **Thread safety.** `Registry`, `Grammar`, and `StateStack` are safe to share across threads: a `Grammar` prepares its rules once and tokenizes from an immutable snapshot, and `StateStack` values are immutable and reusable as `prevState`. `Theme` and `TokenMetadataConfig` are also safe to share. Each call returns its own token array. Custom `IOnigLib` and `GrammarSource` implementations must be thread-safe if shared. See [ARCHITECTURE.md](ARCHITECTURE.md#thread-safety) for details.
- **Per-token background color not rendered.** `CodeHighlighter` applies foreground color and font style from theme rules but drops per-token `background`. Only the theme's default background is used as the container color.

## Acknowledgments

- [vscode-textmate](https://github.com/microsoft/vscode-textmate) — the TypeScript implementation this project ports
- [Joni](https://github.com/jruby/joni) — Java port of the Oniguruma regex engine
- [TextMate](https://macromates.com/) — the original grammar format

## License

[MIT](LICENSE)
