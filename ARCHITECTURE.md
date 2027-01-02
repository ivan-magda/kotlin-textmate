# Architecture

KotlinTextMate is a Kotlin/JVM port of [vscode-textmate](https://github.com/microsoft/vscode-textmate), the TextMate grammar tokenizer that powers syntax highlighting in VS Code. This document maps the architecture, explains key design decisions, and offers an honest retrospective.

The port currently tracks upstream **vscode-textmate 9.3.2** — see [docs/UPSTREAM.md](docs/UPSTREAM.md) for the exact baseline commit.

## Data flow

```text
GrammarReader → RawGrammar → Grammar (prepared rules and injections)
                               │
                 line + previous StateStack + time limit
                               │
                        tokenizeString
                               │
                    scope path + span boundary
                ┌──────────────┴───────────────────┐
          tokenizeLine                       tokenizeLine2
          TextLineTokens                     BinaryLineTokens
                │                                  │
    Token(start, end, scopes)           LineMetadata + TokenMetadataConfig
                │                          (optional immutable Theme)
          Theme.match                              │
                │                           IntArray of pairs
         CodeHighlighter                           │
             Compose                              Editor
```

The parser returns an immutable `StateStack` and a `stoppedEarly` flag in both modes.
A grammar prepares its rules on first use. Every call owns its accumulator. Nested
captures write to that same accumulator and share the line deadline.

## Module map

```
KotlinTextMate/
├── core/           Pure JVM library (Kotlin 2.0, JDK 17)
│   └── dev.textmate
│       ├── regex/          Joni wrapper
│       ├── grammar/
│       │   ├── raw/        JSON and XML plist grammar loading
│       │   ├── rule/       Rule compilation
│       │   └── tokenize/   Tokenizer + state
│       ├── theme/          Theme engine
│       └── registry/       Grammar registry (Registry, GrammarSource)
├── core-android-test/  Android 6 (API 23) smoke test for core
├── compose-ui/     Android library (Compose)
│   └── dev.textmate.compose
├── benchmark/      JMH benchmarks
├── sample-app/     Android demo
└── build-logic/    Included Gradle build for common settings
```

[Build-logic](build-logic/README.md) contains the common settings for JVM, Android/Compose, Detekt, publication, and archives.
The build script for each module contains the settings for that module.
JVM and Android compilation use the JDK toolchain from the version catalog.

The core build generates `TextMateGrammar.VERSION` from `VERSION_NAME`. Define providers inside
the [generateVersionSource registration](core/build.gradle.kts) so the task action avoids a
script reference and stays compatible with the configuration cache.

### Core package layout (`dev.textmate.*`)

- **regex/** — Joni-based Oniguruma wrapper. `IOnigLib`/`OnigScanner` interfaces abstract the regex engine. `OnigString` handles UTF-8 byte↔char offset conversion (critical because Joni operates on byte offsets while the API uses char offsets).
- **grammar/** — Public API entry point: `Grammar` class (compiles raw grammars and exposes `tokenizeLine()` and `tokenizeLine2()`), `Token`/`TokenizeLineResult`, `TextMateGrammar` (version constant). Injection support lives here too: `InjectionSelectorParser` (port of `matcher.ts`) and `InjectionRule` (inline `injections` plus external `injectionSelector` grammars).
- **grammar/raw/** — Data classes (`RawGrammar`, `RawRule`) and `GrammarReader` for loading JSON and XML plist grammars. Captures are `Map<String, RawRule>` (no separate `RawCapture` type — see [No separate RawCapture type](#no-separate-rawcapture-type)). `RawRule` is fully immutable (all `val` fields) and safe to share across `Grammar` instances.
- **grammar/rule/** — Rule hierarchy and compilation: `sealed class Rule` (`CaptureRule`, `MatchRule`, `IncludeOnlyRule`, `BeginEndRule`, `BeginWhileRule`), `RuleFactory` (compiles `RawRule` → `Rule`), `RegExpSource`/`RegExpSourceList` (regex pattern management with anchor caching), `CompiledRule` (OnigScanner wrapper), `IRuleRegistry`/`IRuleFactoryHelper` interfaces. Implementation details are `internal`; `Rule` constructors are `internal` (only `RuleFactory` creates them). `IRuleRegistry.getRule()` returns nullable `Rule?` to handle circular references during compilation.
- **grammar/tokenize/** — Tokenization engine and state: `Tokenizer.kt` (core `tokenizeString` loop), `LineTokens` (token accumulator), `StateStack`/`StateStackImpl` (parser state across lines), `ScopeStack`/`AttributedScopeStack` (scope name tracking).
- **theme/** — Theme engine: `Theme` (scope-to-style resolution via `match()`), `ThemeReader` (JSON parsing, theme merging), `FontStyle`/`ResolvedStyle` (public API). Supports legacy (`settings`) and modern (`tokenColors`) VS Code theme formats. Theme files are production VS Code themes (stripped of JSONC trailing commas).
- **registry/** — Grammar registry: `Registry` (public API for multi-grammar loading and caching), `GrammarSource` (functional interface for on-demand grammar loading). Cross-grammar `include` resolution is wired through `Grammar.grammarLookup`.

### File mapping: vscode-textmate → KotlinTextMate

| vscode-textmate (TypeScript)     | KotlinTextMate (Kotlin)                                                                               | Notes                                                               |
| -------------------------------- | ----------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------- |
| `src/onigLib.ts`                 | `regex/OnigInterfaces.kt`, `OnigString.kt`, `OnigTypes.kt`                                            | `IOnigLib`/`OnigScanner` interfaces                                 |
| (vscode-oniguruma WASM)          | `regex/JoniOnigLib.kt`                                                                                | Joni (Java Oniguruma) with sentinel fallback                        |
| `src/rawGrammar.ts`              | `grammar/raw/RawGrammar.kt`                                                                           | `RawGrammar`, `RawRule`. No separate `RawCapture` — uses `RawRule`  |
| `src/parseRawGrammar.ts` | `grammar/raw/GrammarReader.kt` | Callers select the format explicitly. Both readers use Gson adapters. |
| `src/plist.ts` | `grammar/raw/PlistParser.kt`, `PlistGrammarDecoder.kt` | Iterative XML parsing followed by conversion to a Gson tree |
| `src/rule.ts`                    | `grammar/rule/Rule.kt`, `RuleFactory.kt`, `RegExpSource.kt`, `RegExpSourceList.kt`, `CaptureUtils.kt` | `Rule` sealed hierarchy. `RuleFactory` is `internal object`         |
| `src/rule.ts` (include parsing)  | `grammar/rule/IncludeReference.kt`                                                                    | Sealed class for `$self`, `$base`, `#name`, `scope`, `scope#rule`   |
| `src/grammar/grammar.ts`         | `grammar/Grammar.kt`, `grammar/tokenize/LineTokens.kt`                                                | Shared loop with text and binary accumulators|
| `src/grammar/grammar.ts` (state) | `grammar/tokenize/StateStack.kt`, `AttributedScopeStack.kt`                                           | `StateStack` interface (public) + `StateStackImpl` (implementation) |
| `src/grammar/tokenizeString.ts`  | `grammar/tokenize/Tokenizer.kt`                                                                       | Core `tokenizeString` loop, injections and captures                  |
| `src/theme.ts`                   | `theme/Theme.kt`, `ThemeReader.kt`, `RawTheme.kt`, `grammar/tokenize/ScopeStack.kt`                   | Shared theme trie for scopes and binary output  |
| `src/matcher.ts`                 | `grammar/InjectionSelectorParser.kt`                                                                  | Scope selector matching; drives injection grammars (`InjectionRule.kt`) |
| `src/registry.ts`                | `registry/Registry.kt`, `registry/GrammarSource.kt`                                                   | Simplified: no theme provider, grammar lookup via `GrammarSource`   |
| `src/main.ts`                    | `grammar/TextMateGrammar.kt`                                                                          | Version constant only; public API lives on `Grammar`                |
| `src/encodedTokenAttributes.ts`  | `grammar/EncodedTokenAttributes.kt`, `theme/FontStyleMask.kt` | Metadata words with Java and Kotlin decoders |

## Key design decisions

### Loading grammars

Use `GrammarReader.readGrammar` for JSON and `readGrammarFromPlist` for XML.
Both require a non-blank string `scopeName` before a grammar can enter the registry.
The plist reader skips external declarations without fetching DTDs. It limits nesting
to 255 dictionaries and arrays, including the root dictionary, before recursive
conversion and deserialization. The optional `<plist>` wrapper adds no depth.

### Binary tokenization

`Grammar.tokenizeLine2` runs the same matching loop and deadline checks as `tokenizeLine`.
The binary accumulator emits start/metadata pairs in an `IntArray`. For each span, `LineMetadata`
reuses the common prefix of the previous scope path and computes only the changed suffix.
Overrides apply to the output word. No metadata is carried in the parser state, so a caller
can alternate formats or change the configuration on the same grammar between lines.
Adjacent spans with equal words merge except on lines containing right-to-left text.

### Theme resolution

Both paths use the same trie. At each level, the most specific matching selector
contributes its style. A parent pattern can constrain this choice, and `>` requires
the immediate parent. Unspecified fields inherit from outer scopes. An explicit
empty font style clears the inherited flags. Compared with 0.3.1, a more specific
parent wins over a later general rule. Competing parent rules at a single depth
no longer contribute separate fields.

Compose calls `Theme.match(scopes)` on text tokens. Consumers that keep those scopes
can apply a different theme without parsing the text again. Packed output binds
one theme to the configuration for the call. If a caller changes the theme or
language settings, it must regenerate its packed output and replace the corresponding
palette, including lines whose syntax state compares equal. A grammar change
requires a fresh parse from the first line.

The palette reserves ID 0 for an unset color. The usual allocation order follows
vscode-textmate. If a background would exceed 255, the theme reserves space for
backgrounds first, then allocates foregrounds. Packed output inherits the nearest
representable color for IDs above 255 (background) or 511 (foreground).
`Theme.match(scopes)` still resolves these colors to full ARGB values.

### Graceful regex degradation

Joni (Java Oniguruma) cannot compile patterns with backreferences inside lookbehind assertions (e.g., `(?<=_\1)`). Instead of crashing, `JoniOnigLib.compilePattern()` catches `JOniException` and returns a never-matching sentinel regex `(?!)`. Pattern indices stay stable (critical for rule ID mapping). Unsupported patterns silently never match; text falls through to the parent scope.

**Why:** A single unsupported pattern in a 3000-rule grammar should not crash the entire tokenizer. In practice, only 1 pattern out of the 4 shipped grammars is affected (Markdown strikethrough). Tests compare an internal snapshot of the rejected static patterns, including resolved anchor variants.

### Regex cache lifetime

The rule compiler passes a read-only `GrammarPatterns` list through `IOnigLib`.
A wrapper that forwards the list preserves the distinction between static patterns
and `end` or `while` patterns built from document text. Joni shares compiled static
patterns across scanners in the same library. Resolved delimiters stay with the
active scanner and never receive a shared cache slot. If a wrapper copies the list
or an external caller supplies plain strings, Joni keeps the compiled expressions
and search caches local to that scanner.

Each thread can reuse the last search for the same `OnigString` when moving
forward without passing the match. Patterns with `\G` depend on the search start,
and `\K` can hide a consumed prefix, so both bypass search-result reuse.

### Line time limits

After preparing the grammar and encoding the input, the tokenizer starts one monotonic deadline for
the line. Normal rules, injections, while conditions and nested captures share that deadline. The
built-in Joni scanner passes the remaining nanoseconds to each matcher. Joni checks its timeout
during backtracking at a single start position. A search with many short attempts can exceed the
budget without a native check. We check again before accepting the result and report a late scan
as `stoppedEarly`, but the caller can still wait longer than the requested limit. Custom scanners
run to completion before the tokenizer can check the budget again.

A timeout leaves the rest of the line under the current scope and sets `stoppedEarly`. A timed-out
while condition keeps its frame. If Joni detects a thread interrupt, the scanner restores the
interrupt flag and throws `CancellationException`.

### No separate RawCapture type

In TextMate grammars, captures are `Map<String, Rule>` — the values have the same structure as rules (can have `name`, `patterns`, etc.). Rather than creating a redundant `RawCapture` data class, we reuse `RawRule` directly for captures. `RuleFactory.compileCaptures()` parses the string keys as capture group indices.

Gson maps the JSON key `while` to `RawRule.whilePattern` with `@SerializedName("while")`.

### `applyEndPatternLast` as `Int?` with `BooleanOrIntAdapter`

Production VS Code grammars use `1`/`0`. First-mate test fixture grammars use `true`/`false`. JavaScript is lenient about truthiness; Kotlin/Gson is not. A `@JsonAdapter(BooleanOrIntAdapter::class)` on the field coerces both to `Int?`, then `RuleFactory` converts to `Boolean` at the compilation boundary.

### Per-Grammar rule ID caching

`RawRule` is fully immutable (all `val` fields). Rule IDs are cached externally in each `Grammar` instance via an `IdentityHashMap<RawRule, RuleId>`, exposed through `IRuleFactoryHelper.getCachedRuleId()`/`cacheRuleId()`. This prevents infinite recursion when grammars have circular `$self` references — the same `RawRule` instance hit a second time returns its pre-assigned ID immediately.

This departs from vscode-textmate, which stores the ID on the rule object itself (`rule.id`). The per-Grammar cache avoids cross-grammar pollution when multiple `Grammar` instances share the same `RawGrammar` object graph, and preserves `data class` semantics (stable `equals`/`hashCode`). `IdentityHashMap` (not `HashMap`) is required because structurally-equal `RawRule` objects at different tree positions must compile to independent rules. No `deepClone()` is needed.

### Recursive includes

A named include can refer to a reserved rule ID before compilation finishes.
The compiler keeps the reference. It marks a branch as dependent on recursion
only if it can contribute patterns solely through such references. This carries the
dependency across begin rules, which start separate scanners.

Each scanner expands include-only rules in grammar order. It remembers branches
that encounter an include-only cycle or a marked dependency. Revisiting those
branches would enumerate many paths to the same patterns. Independent siblings
can still contribute duplicate patterns, which a custom scanner can observe.
The traversal state is local to construction of the scanner's pattern list.

### Anchor caching in RegExpSource

Patterns containing `\A` (start-of-string) or `\G` (previous match position) need 4 regex variants (each anchor allowed or disallowed). `RegExpSource` precomputes all 4 string variants at construction time and stores them in an `AnchorCache`. `RegExpSourceList` maintains 5 compiled scanner cache slots (1 no-anchor + 4 anchor combinations). This avoids regex recompilation during the hot tokenization loop.

In [RegExpSource](core/src/main/kotlin/dev/textmate/grammar/rule/RegExpSource.kt), keep the
property setter private so its JVM signature does not clash with the explicit `setSource` method.
This preserves the update logic without exposing a mutable field through `@JvmField`.

### Line boundaries

Pass a line without its terminator. The tokenizer adds one newline for grammar rules
that match the end of the line. A text token can include this newline at its end, so
clamp `endIndex` to the input length before taking a substring. The binary path
omits spans starting at the synthetic newline. For an empty line it returns one
pair at offset zero using the final scope path.

## Thread safety

vscode-textmate is single-threaded (JavaScript), so synchronization and immutable snapshots are port-specific additions. `Registry`, `Grammar`, and `StateStack` are designed to be shared across threads without creating one grammar per thread.

**Safe to share across threads:**

- `Registry` — concurrent `loadGrammar` calls for the same scope share one result. `addGrammar` invalidates cached entries for that scope. `GrammarSource` and cross-grammar lookups run outside the registry lock. If a loader needs a grammar that is waiting on that loader, the cyclic dependency fails with an `IllegalStateException`.
- `Grammar` — rule preparation (root compilation, external grammar and injection lookup) runs once lazily under a lock and is published as an immutable snapshot. Tokenization reads only that snapshot. Rule regex caches use safe publication; rules whose end/while pattern depends on backreferences synchronize source updates and compilation per rule.
- `StateStack`, `StateStackImpl` — immutable linked lists. `resetForLine()` returns a stack with transient positions cleared without mutating shared frames; `clone()` returns `this` because the stack is immutable. The same `prevState` can be reused concurrently for different tokenizations.
- `Theme` and `TokenMetadataConfig` have immutable inputs and thread-safe lookup caches.
- `ScopeStack`, `AttributedScopeStack` — immutable linked lists
- `CompiledRule` and `JoniOnigScanner` share compiled patterns and isolate search results per thread.
- `OnigString` builds both UTF-8 / UTF-16 offset maps together on first use for multibyte text. Treat its byte array as read-only.
- `JoniOnigLib` uses concurrent collections for shared definitions and sentinel tracking.

**Concurrency boundaries:**

- Each tokenization session owns its own `StateStack`, `LineTokens`, and token list. Do not mutate or share an in-progress token list between threads.
- Custom `IOnigLib`, `GrammarSource`, and scanner implementations are called without registry locks during loading and tokenization and must be thread-safe if shared.
- Loading and preparation share a result among concurrent callers. Before a thread waits, `PendingLoad` checks the chain of pending loads for a cycle. It tracks only waits inside the library. A callback must avoid cycles involving its own locks or executors.

## Retrospective

### What works well

**Faithful port with clean Kotlin idioms.** The codebase maps closely enough to vscode-textmate that cross-referencing is straightforward, but uses Kotlin idioms where they improve readability: sealed class hierarchy for rules, data classes for tokens, `internal` visibility for implementation details, `@SerializedName`/`@JsonAdapter` for Gson quirks.

**Layered caching.** Rules reuse scanners for each anchor combination. Static patterns can share a compiled Joni regex even when the surrounding rule uses different delimiters. See [benchmark results](docs/BENCHMARK.md).

**Graceful degradation.** The sentinel pattern mechanism is well-designed: unsupported regex patterns silently become no-ops, indices stay stable, and tests track rejected patterns by identity. Only 1 out of ~4500 patterns across 4 grammars degrades.

**Shared parser.** Compose can keep scope boundaries while editors can consume packed attributes from the same grammar.

**Test infrastructure.** Dual conformance testing (64 first-mate tests + 4 golden snapshot tests) against two independent reference implementations provides strong correctness guarantees, plus dedicated injection/scope-selector tests (`InjectionSelectorParserTest`, `InjectionGrammarTest`). The sentinel regression test catches regex engine issues early.

**Immutable `RawRule` with per-Grammar ID caching.** Rule IDs are cached in an `IdentityHashMap<RawRule, RuleId>` per `Grammar`, keeping `RawRule` fully immutable. Multiple `Grammar` instances safely share the same `RawGrammar` without cloning.

### What I would change in a v2

**Tighten the public API surface.** The `grammar.rule` package leaks ~10 types that should be `internal`: `Rule` hierarchy, `RuleId`, `CompiledRule`, `IRuleRegistry`, `IRuleRegistryOnigLib`. These are visible because `Grammar` directly implements `IRuleFactoryHelper` + `IRuleRegistryOnigLib`. A v2 should delegate to an internal helper object instead of implementing these interfaces on `Grammar` itself. Similarly, `StateStackImpl` should be `internal` — consumers only need the `StateStack` interface.

**Reduce per-token allocations in `getScopeNames()`.** Every call to `ScopeStack.getSegments()` allocates a list and reverses it. Since `ScopeStack` is immutable, the result could be cached as a lazy field. At ~5 tokens per line and ~100k lines/sec, this adds up.

**Pool `OnigString` or avoid the `+ "\n"` allocation.** Every line creates a new `String` via concatenation and a new `ByteArray` via `toByteArray()`. A reusable byte buffer with the `\n` appended directly would eliminate two allocations per line.

**`CaptureRule` should not extend `Rule`.** It overrides all three abstract methods (`collectPatterns`, `compile`, `compileAG`) with `throw UnsupportedOperationException`. This is a Liskov Substitution violation. A v2 could extract `CompilableRule` as the base and keep `CaptureRule` separate.

**Observability for degraded patterns.** The set of rejected patterns is `internal` — consumers have no way to know why certain syntax isn't highlighted. An optional diagnostic callback or a public `diagnostics()` method would help integrators debug grammar issues.

**Compose UI tests.** The existing tests cover state selection after a timeout. `CodeHighlighter` (token→AnnotatedString conversion) is testable without an Android emulator and should have unit tests covering index clamping, font style mapping, and empty-line handling.
