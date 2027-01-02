# CSS selector lookbehinds in Joni

With the [VS Code CSS grammar](https://github.com/microsoft/vscode/blob/2b340e82846db589c2575b1aee8aa9edb49c1479/extensions/css/syntaxes/css.tmLanguage.json#L1792),
Joni 2.2.12 rejects three selector patterns. In `body { color: red; }`, the tag
loses its scope even though the property and value still have theirs.

## Editing a local copy for Joni

The following trial uses the grammar from [vscode-css at de9e6be](https://github.com/microsoft/vscode-css/blob/de9e6beee756760f31b15efbd782735fc25de3db/grammars/css.cson#L1951).
KotlinTextMate leaves the grammar unchanged. To repeat the trial, edit the
initial lookbehind in each of these three decoded expressions in `source.css`.

- `repository.selector.begin`
- `repository["shared-names"].patterns[0].begin`
- `repository["shared-names"].patterns[1].begin`

Split the two variable-width alternatives as shown below. Each branch has
a fixed width and the one-character escape already covers one hex digit.
Keep the rest of each pattern, including the selector's semicolon alternative
and all escape checks in the **lookahead**.

```diff
-(^|[^\:])\s
+^\s | ([^\:])\s

-\\(?:[0-9a-fA-F]{1,6}|.)
+\\. | \\[0-9a-fA-F]{2} | \\[0-9a-fA-F]{3} | \\[0-9a-fA-F]{4} | \\[0-9a-fA-F]{5} | \\[0-9a-fA-F]{6}
```

Serialize the edited grammar and register it once for standalone CSS and
both HTML and PHP hosts. Check the tag scope at `[0, 4)` for standalone
`body` and at `[8, 12)` for `<style> body { color: red; }</style>`.
Without the space after `<style>`, the preceding `>` prevents a tag match.
The PHP host also requests `text.html.php.blade`, which is absent from
the VS Code snapshot.

## Limitations

On `a button {` from offset 1, the selector must match at `[2, 2)` with
group 1 at `[0, 1)`. The split retains that capture. On ` button {`,
the original start-of-line branch captures an empty string at offset zero.
The split leaves group 1 unmatched. KotlinTextMate represents both as
`[0, 0)`, but vscode-oniguruma 2.0.1 distinguishes them. Keep the original
grammar for other engines and for consumers that need that distinction.

The edit retains the grammar's `\s` check. With a non-breaking space (U+00A0)
between `a` and `button`, the reference still matches at offset 2, but Joni
misses the selector. See [Unicode shorthand classes](https://github.com/ivan-magda/kotlin-textmate/issues/83).
