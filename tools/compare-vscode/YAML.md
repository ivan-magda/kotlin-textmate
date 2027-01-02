# YAML compatibility checks

Reproduce [#77](https://github.com/ivan-magda/kotlin-textmate/issues/77) with
the [comparison tool](README.md) and the six [pinned YAML grammars](https://github.com/microsoft/vscode/tree/2b340e82846db589c2575b1aee8aa9edb49c1479/extensions/yaml/syntaxes).

```sh
node tools/compare-vscode/compare.mjs --targeted tools/compare-vscode/yaml.json
./gradlew :core:test --tests 'dev.textmate.regex.YamlPatternTest'
```

Inspect suite `extra` in `build/compare-vscode/result/report.json`. The 47
[documents](yaml.json) start with fresh states and leave the baseline expectations
unchanged. With Joni 2.2.12, 75 of 92 lines differ in text tokens, 53 in depth
and 55 in unthemed binary tokens. The first 30 documents reproduce 44 text
differences in 48 lines. Only the Markdown host requests scopes missing from
the pinned pool. All six YAML grammars are present.

## Reaching the versioned rules and front matter

- `yaml-1.1-block-sequence.yaml` selects YAML 1.1 through `source.yaml` with
  `%YAML 1.1` and `---`. The reference marks the hyphen in `- item` as
  `punctuation.definition.block.sequence.item.yaml`. Joni marks it invalid
  and treats `- next` as plain text.
- `yaml-1.1-invalid-tag-escape.yaml` and `yaml-1.2-invalid-tag-escape.yaml`
  isolate the two malformed percent escape rules. The latter uses the
  default version. On `!%GG item` the reference marks `%GG` at `[1, 4)` as
  invalid. Joni gives it `storage.type.tag.shorthand.yaml`. The stack depths agree.
- `yaml-front-matter.md` starts in `text.html.markdown`. The opening `---`
  has identical tokens but leaves the reference at depth 4 and Kotlin
  at depth 3. The reference checks the YAML `while` rule on `key: value`.
  The missed opener keeps Kotlin from reaching that rule. Both engines agree
  again at the closing `---` and on the following paragraph. The Markdown
  strikethrough fallback is tracked separately in [#9](https://github.com/ivan-magda/kotlin-textmate/issues/9).

## Character classes that compile

In YAML 1.0 and 1.1, `[\x{85 2028 2029}\r\n]++` can treat `x` as a line break.
On a line containing only `x`, the token includes the synthetic newline at
`[0, 2)`. The reference reports `invalid.illegal.unrecognized.yaml` at `[0, 1)`.

In these classes, write one escape per code point. Use
`[\x{85}\x{2028}\x{2029}\r\n]++` for breaks and replace
`\x{FEFF FFFE FFFF}` with `\x{FEFF}\x{FFFE}\x{FFFF}` in the YAML 1.2 key
class. That lets `Foo` and `x` start plain keys. The block rule still has
to match to assign a key scope.

## Expressions rejected by Joni

The static scan finds 14 distinct expressions in 26 fields. Filter
`report.json` for `kind == "rejected"` and scopes starting with `source.yaml`
to find each source and all copies. The rows below group identical expressions.

In a separate trace the reference selected all 14 expressions across these
documents. Disabling each expression in turn changed tokens or stack depth in
at least one document. Joni reported 12 of the 14 rejections during tokenization.
Only its static scan reported the YAML 1.1 flow timestamp and legacy front
matter `while` expressions.

| YAML scope suffix | Rule or field | Fields | Check or alternative |
| --- | --- | ---: | --- |
| 1.0, 1.1 | block-mapping begin | 2 | Check the prefix at the enabled `\G` position |
| 1.0, 1.1 | block-sequence begin | 2 | Check the same prefix before `- item` |
| 1.2 | block-mapping begin | 1 | Check the prefix and key class for `x: 2` |
| 1.2 | block-sequence begin | 1 | Compare `- item` with `key: - item` |
| embedded | block-mapping begin | 1 | Check a key after spaces or tabs, including `x:  a: 2` |
| embedded | block-sequence match | 1 | Check `--- - item`. The suffix after the marker permits spaces only |
| 1.0, 1.1, 1.2 | flow-map-value-json begin | 3 | Look back past spaces and tabs from each colon |
| root | legacy front matter begin | 1 | Check `---` and trailing whitespace before `\G$` |
| root | legacy front matter while | 1 | Replace ` {3,0}` with `(?> {0,3})` |
| 1.0, 1.1, 1.2 | double-escape match | 3 | Use atomic repeats of zero to 2, 4 or 8 non-quote characters |
| 1.0, 1.1 | tag-property or directives match | 4 | After `%`, repeat the expanded non-break class atomically up to twice |
| 1.2, embedded | directives or tag-property match | 4 | After `%`, use `(?>[^\r\n\t ]{0,2})` |
| 1.1 | tag-implicit-plain-in match | 1 | Use `(?>[0-9]{1,2})` in a flow timestamp |
| 1.1 | tag-implicit-plain-out match | 1 | Use the same repeat in a block timestamp |

Descending bounds consume greedily without giving characters back.
`a{2,0}a` fails on `aa` and matches `aaa`. Swapping the bounds alone would
also accept `aa`. The [scanner tests](../../core/src/test/kotlin/dev/textmate/regex/YamlPatternTest.kt)
exercise portable alternatives. KotlinTextMate leaves the grammar unchanged.

## Remaining lookbehind constraints

For the versioned block rules, reject a prefix ending in `---` or one
ending in a colon with any non-space, non-tab character before it.
Preserve the original search start and capture ranges. With `\G` disabled
the same rule must not match an ordinary key later on the line. Embedded
rules can search beyond the start offset and have different whitespace checks.

Checking the versioned block prefixes alone in a local trial left six of
the first 48 lines different. Expanding the lists alone left 44. Applying
both matched all 48. In `services:`, the reference assigns
`entity.name.tag.yaml` to `[0, 8)` and `punctuation.separator.map.value.yaml`
to `[8, 9)`.

Both quoted flow maps still differed on line one. In `m: {"a": 3}` and
`m: {"key":2}`, the value separators start at 7 and 9 respectively. A separate
trial checked for a quote, closing bracket, closing brace or line start
before optional horizontal whitespace. The separator, number, closing brace
and following `next: 4` then matched the reference. A rejected colon must
leave later candidates visible.

These prefix checks remain experimental. For example, at search offset 0
on `🎉: Foo: 2\n`, the YAML 1.2 block mapping has an unmatched first capture.
The reference scanner reports `[11, 11)` for it and uses `0xffffffff` for
both endpoints on the ASCII equivalent. Kotlin represents an absent group
as `[0, 0)`. Compare participating ranges and unmatched groups separately. A future fix must also
respect the line deadline during long searches and repeated rejections.
