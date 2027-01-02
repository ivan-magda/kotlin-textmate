# Fifteen rejected lookbehinds

[Issue #80](https://github.com/ivan-magda/kotlin-textmate/issues/80) tracks these rules.
All 15 have a visible or state difference on at least one example with the pinned grammars.
These are known limitations. The examples use the original patterns throughout.

Run from the repository root with the [comparison setup](README.md).

```sh
node tools/compare-vscode/compare.mjs --targeted tools/compare-vscode/lookbehinds.json
```

The extra suite has 29 documents and 130 lines. On the initial run 62 lines differed
in text tokens, 31 in depth and 27 in unthemed binary tokens. These overlap on 66
distinct lines. No line stopped early. The extra suite stays outside the historical
expectations. Inspect `report.json` for details, including the individual static
failures and the separate unresolved lookups.

## How to read the examples

Offsets are UTF-16 and ends are exclusive. Each document starts fresh. A separate
trace of the reference scanner recorded the expression selected at each search
using the returned pattern index. Each row below has a corresponding match in that
trace. A static failure by itself cannot tell us if the rule ran. For example, the
two conditional rules in TeX only run inside the outer block that Joni already missed.

| Grammar and field | Input and reference result | Joni result |
| --- | --- | --- |
| Julia `keyword/patterns/8/match` | `import Foo as Bar` gives `as` [11, 13) the scope `keyword.control.as.julia` | Part of `source.julia` |
| Ruby `patterns/106/begin` | `items.each do \|name\|` gives `name` [15, 19) the scope `variable.other.block.ruby` | Plain name between two operators |
| TeX `iffalse-block/begin` | Two spaces then `\iffalse` opens depth 2. The next line is a comment | Depth 1 and ordinary text |
| TeX `conditionals/begin` | Nested `  \iftrue` enters depth 3 in `nested.tex` | Depth 1 |
| TeX `conditionals/end` | The first `  \fi` restores depth 2. The next line stays commented | Depth 1 and ordinary text |
| Math `math_inline_single/match` | `before $x$ after` has math punctuation at [7, 8) and [9, 10) | Plain paragraph |
| Math `math_inline_double/match` | `before $$x$$ after` has math punctuation at [7, 9) and [10, 12) | Another rule gives both delimiters `markup.math.inline.markdown` |
| Math `single_dollar_math_block/begin` | A line containing `$` opens math. The next line `x` has `meta.embedded.math.markdown` | Plain paragraph |
| Math `double_dollar_math_block/begin` | A line containing `$$` opens math. A later `$$` restores depth 1 | Inline delimiters, plain middle line, depth 3 on the closer |
| Log `patterns/2/match` | `V hello` begins with `log.verbose` | Plain text |
| Log `patterns/5/match` | `D hello` begins with `log.debug` | Plain text |
| Log `patterns/8/match` | `I hello` begins with `log.info` | Plain text |
| Log `patterns/11/match` | `W hello` begins with `log.warning` | Plain text |
| Log `patterns/14/match` | `E hello` begins with `log.error` | Plain text |
| Log `patterns/16/match` | `31-12-2026` gets `log.date` at [0, 10) | `log.constant` |

## Controls and hosts

- Julia string and identifier controls agree. Ruby brace blocks also lose the parameter
  scope. An unrelated pipe, the body, `end` and the next statement agree.
- TeX and LaTeX agree again after the outer close. Top-level `\iftrue` alone
  misses the nested rule on both engines. In the combined Markdown and LaTeX
  grammar the plain paragraph only reaches the opening false block in the reference.
  The fenced LaTeX example reaches all three expressions in the reference.
  On the original Kotlin baseline the opening fence itself differed. With the
  [recursive include fix](https://github.com/ivan-magda/kotlin-textmate/pull/88),
  both engines enter the embedded grammar at depth 3. Joni still misses
  `\iffalse`, so the line `inside` lacks its comment scope.
- Markdown registers the block, inline and codeblock injections on `text.html.markdown`.
  All four rejected math expressions are distinct from the strikethrough fallback.
  Escaped delimiters, an unfinished inline span and fenced math agree. Adjacent spans
  differ. An unclosed double-dollar block keeps the following line in math only on
  the reference. After a closed block the next prose line agrees.
- Each level also fails after spaces or digits and a space. A preceding word and a
  longer identifier suppress it on both sides. On `2026-01-02 12:34:56 I Hello`
  both engines use other date and time rules for [0, 10) and [11, 19).
  Both leave the letter in plain text. Bracketed and spelled-out levels agree.
- Ruby, LaTeX and the Markdown hosts request some scopes outside the pinned pool.
  The Ruby block rule, TeX grammar, math injections and shared math grammar are
  all present. Use the `missing` findings for the complete per-engine lists.
