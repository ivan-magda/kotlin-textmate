#!/usr/bin/env bash
set -eu

if [[ -z "${JDK27_HOME:-}" || ! -x "$JDK27_HOME/bin/java" ]]; then
    echo 'Set JDK27_HOME to the location of a JDK 27 installation.' >&2
    exit 2
fi

revision=2b340e82846db589c2575b1aee8aa9edb49c1479
path=extensions/javascript/syntaxes
syntaxes="${TEXTMATE_CORPUS:-build/check-jdk27}/$path"
mkdir -p "$syntaxes"
for file in 'JavaScript.tmLanguage.json' 'Regular Expressions (JavaScript).tmLanguage'; do
    if [[ ! -f "$syntaxes/$file" ]]; then
        curl --remove-on-error -fsSL "https://raw.githubusercontent.com/microsoft/vscode/$revision/$path/${file// /%20}" \
            -o "$syntaxes/$file"
    fi
done
(cd "$syntaxes" && shasum -a 256 -c - <<'EOF'
db6f17f15bc4f5e860a3b8fa6055a69720a53df845c8d5121cdc4f128c16291f  JavaScript.tmLanguage.json
00108c41e49aa8312f0e94e1da961580d79c92b64eab0d608f9071d1081718ef  Regular Expressions (JavaScript).tmLanguage
EOF
)

# Each child gets its own warnings and failure chain. Report every input even after a failure.
result=0
for mode in default deny; do
    flags=(-cp "$1")
    if [[ "$mode" == deny ]]; then flags+=(--illegal-final-field-mutation=deny); fi
    for input in minimal javascript plist theme; do
        "$JDK27_HOME/bin/java" "${flags[@]}" tools/check-jdk27/LoaderCheck.java \
            "$mode" "$input" "$syntaxes" || result=1
    done
done
exit "$result"
