# Benchmark Results

Tracking issue: [#19](https://github.com/ivan-magda/kotlin-textmate/issues/19).
Implementation: [PR #24](https://github.com/ivan-magda/kotlin-textmate/pull/24).

## Setup

- **Framework:** kotlinx-benchmark 0.4.16 (JMH)
- **Full run:** 1 fork, 5 warmup + 5 measurement iterations, 2s each
- **Machine:** macOS, JVM target 17
- **Scope:** `tokenizeLine()` loop only — grammar loading and pattern compilation excluded via `@Setup(Level.Trial)`

## Corpus Files

| Grammar    | Corpus           |  Lines |
| ---------- | ---------------- | -----: |
| Kotlin     | `large.kt.txt`   |  1,659 |
| JSON       | `large.json.txt` |  3,574 |
| Markdown   | `large.md.txt`   | 15,697 |
| JavaScript | `jquery.js.txt`  |  8,829 |

Corpus files live in `shared-assets/benchmark/`.

## CI regression check

Pull requests run the smoke benchmark for information. On pushes to `main`, the
[workflow](../.github/workflows/benchmark.yml) runs the full benchmark on the
first parent and then the pushed commit, in separate checkouts on the same runner.
The [check](../.github/scripts/check_regression.py) fails if any grammar takes
more than 20% longer than on the parent. Download the job artifact for both JMH reports.

The dashboard tracks only the pushed commit from each pair. The job summary also
shows the historical median for context. It excludes all attempts at the current
SHA, takes up to 19 prior results per benchmark (at least 9), and filters outliers
using the 1.5 × IQR rule. Times across [different runners](https://github.com/ivan-magda/kotlin-textmate/issues/58)
can vary enough to cross the threshold even on the same commit.

## Multi-Line Tokenization

```
Benchmark                         (grammar)  Mode  Cnt    Score    Error  Units
TokenizerBenchmark.tokenizeFile      kotlin  avgt    5   20.93 ±  0.09   ms/op
TokenizerBenchmark.tokenizeFile        json  avgt    5    7.81 ±  0.03   ms/op
TokenizerBenchmark.tokenizeFile    markdown  avgt    5  164.03 ±  1.21   ms/op
TokenizerBenchmark.tokenizeFile  javascript  avgt    5  857.43 ± 55.47   ms/op
```

### Throughput

| Grammar    |  ms/op |   Lines/sec | ms per 1000 lines |
| ---------- | -----: | ----------: | ----------------: |
| Kotlin     |  20.93 |  **79,300** |              12.6 |
| JSON       |   7.81 | **457,600** |               2.2 |
| Markdown   | 164.03 |  **95,700** |              10.4 |
| JavaScript | 857.43 |  **10,300** |              97.1 |

PoC target (<100 ms per 1000 lines) met for all grammars.

### Analysis

- **JSON is extremely fast** — tiny grammar (16 rules), repetitive structure.
- **Markdown** has the most lines (15.7k) but good per-line throughput (~0.01 ms/line) despite 169 rules + 72 while-rules.
- **JavaScript is the outlier** — largest grammar (233 rules, 310 includes) and dense source (jQuery). Unresolved `source.js.regexp` includes ([#16](https://github.com/ivan-magda/kotlin-textmate/issues/16)) cause regex literal patterns to fall through, adding wasted matching attempts.

## Single-Line Tokenization

Requested by [@RedCMD](https://github.com/ivan-magda/kotlin-textmate/issues/19#issuecomment-3930088133). Corpus: [`c.tmLanguage.json`](https://github.com/RedCMD/Lag-Syntax-Highlighter/blob/main/syntaxes/c.tmLanguage.json) — a ~420k character single-line JSON file.

| Grammar                                                                                                            |       ms/op | chars/sec |
| ------------------------------------------------------------------------------------------------------------------ | ----------: | --------: |
| JSON (VS Code built-in)                                                                                            | 9,058 ± 170 |      ~46k |
| JSON ([RedCMD's](https://github.com/RedCMD/TmLanguage-Syntax-Highlighter/blob/main/syntaxes/json.tmLanguage.json)) |  3,996 ± 50 |     ~105k |

RedCMD reports ~500k chars/sec in VS Code with the same grammar — about 4.7x faster. RedCMD's grammar is 2.3x faster than the VS Code built-in on the same file.

## Comparison with Other Engines

| Engine             | Language          | Lines/sec (jQuery) |
| ------------------ | ----------------- | ------------------ |
| **KotlinTextMate** | Kotlin/JVM        | **10,300**         |
| vscode-textmate    | TypeScript/Node   | ~5,600–18,300      |
| syntect            | Rust              | ~13,000            |
| Atom               | C++ (tree-sitter) | ~1,500             |

Sources: vscode-textmate numbers from its own benchmarks, syntect from `syncat` benches, Atom from GitHub blog posts.

## Regex Engine Microbenchmarks

`OnigBenchmark` isolates `OnigString` UTF-8 offset conversion and `OnigScanner` overhead on ASCII, mixed multi-byte text (accented characters, CJK, and emoji), and a long mixed line.

```bash
# Build the benchmark JARs
./gradlew :benchmark:mainBenchmarkJar :benchmark:jar
CP="benchmark/build/benchmarks/main/jars/benchmark-main-jmh-JMH.jar:benchmark/build/libs/benchmark.jar:core/build/libs/core.jar"

# Run the Onig microbenchmarks
java -cp "$CP" org.openjdk.jmh.Main OnigBenchmark -p scenario=ascii,mixed,long

# Allocation profile for the Onig microbenchmarks
java -cp "$CP" org.openjdk.jmh.Main OnigBenchmark -p scenario=mixed -prof gc -f 3 -wi 5 -i 5
```

## Running Benchmarks

```bash
# Full run (~8-10 min)
./gradlew :benchmark:benchmark

# Quick sanity check (~1 min)
./gradlew :benchmark:smokeBenchmark

# Allocation profiling (manual JAR)
./gradlew :benchmark:mainBenchmarkJar :benchmark:jar
CP="benchmark/build/benchmarks/main/jars/benchmark-main-jmh-JMH.jar:benchmark/build/libs/benchmark.jar:core/build/libs/core.jar"
java -cp "$CP" org.openjdk.jmh.Main -prof gc -f 3 -wi 5 -i 5 TokenizerBenchmark
```
