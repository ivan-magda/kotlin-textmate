#!/usr/bin/env python3
"""Gate on paired JMH reports. Cross-runner history is advisory only."""

import argparse
import json
import math
import os
from pathlib import Path
import statistics
import sys

THRESHOLD = 0.20
# Preserve the original 20-point window and 10-point minimum, including the candidate.
MAX_PRIOR = 19
MIN_PRIOR = 9


def load_scores(path: Path) -> dict[str, float]:
    scores = {}
    for row in json.loads(path.read_text(encoding="utf-8")):
        # Match github-action-benchmark's JMH series names on gh-pages.
        params = json.dumps(row["params"], separators=(",", ":"), sort_keys=True)
        name = f'{row["benchmark"]} ( {params} )'
        metric = row["primaryMetric"]
        score = metric["score"]
        if row["mode"] != "avgt" or metric["scoreUnit"] != "ms/op":
            raise ValueError(f"Expected avgt in ms/op for {name} in {path}")
        if not math.isfinite(score) or score <= 0:
            raise ValueError(f"Invalid score for {name} in {path}: {score}")
        if name in scores:
            raise ValueError(f"Duplicate benchmark in {path}: {name}")
        scores[name] = score
    if not scores:
        raise ValueError(f"No benchmark results in {path}")
    return scores


def iqr_filter(values: list[float]) -> list[float]:
    s = sorted(values)
    n = len(s)
    q1 = statistics.median(s[: n // 2])
    q3 = statistics.median(s[(n + 1) // 2 :])
    iqr = q3 - q1
    lo = q1 - 1.5 * iqr
    hi = q3 + 1.5 * iqr
    return [v for v in values if lo <= v <= hi]


def historical_medians(entries: list[dict], sha: str) -> dict[str, float]:
    history: dict[str, list[float]] = {}
    for entry in entries:
        # Remove every attempt before selecting the window, even on late reruns.
        if entry["commit"]["id"] == sha:
            continue
        for bench in entry["benches"]:
            if bench["unit"] == "ms/op":
                history.setdefault(bench["name"], []).append(bench["value"])

    return {
        name: statistics.median(iqr_filter(values[-MAX_PRIOR:]))
        for name, values in history.items()
        if len(values) >= MIN_PRIOR
    }


def load_history(path: Path, sha: str) -> dict[str, float]:
    if not path.is_file():
        return {}
    content = path.read_text(encoding="utf-8").removeprefix("window.BENCHMARK_DATA = ")
    entries = json.loads(content)["entries"].get("KotlinTextMate Benchmark", [])
    return historical_medians(entries, sha)


def compare(
    parent: dict[str, float], candidate: dict[str, float], medians: dict[str, float]
) -> tuple[str, bool]:
    if parent.keys() != candidate.keys():
        raise ValueError(f"Unmatched benchmarks: {sorted(parent.keys() ^ candidate.keys())}")

    lines = [
        "## Full benchmark (ms/op)",
        "",
        f"Fail if the candidate takes more than {THRESHOLD:.0%} longer than its parent on this runner.",
        "",
        "| Benchmark | Parent | Candidate | Change | Result | Historical median (advisory) |",
        "| --- | ---: | ---: | ---: | --- | ---: |",
    ]
    failed = False
    for name, score in sorted(candidate.items()):
        baseline = parent[name]
        ratio = score / baseline
        regression = ratio > 1 + THRESHOLD
        failed |= regression
        status = "REGRESSION" if regression else "OK"
        median = f"{medians[name]:.2f}" if name in medians else "—"
        lines.append(
            f"| {name.rsplit('.', 1)[-1]} | {baseline:.2f} | {score:.2f} | "
            f"{ratio - 1:+.2%} | {status} | {median} |"
        )

    return "\n".join(lines), failed


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("parent", type=Path)
    parser.add_argument("candidate", type=Path)
    parser.add_argument("--history", type=Path, required=True)
    parser.add_argument("--sha", required=True)
    args = parser.parse_args()

    try:
        medians = load_history(args.history, args.sha)
    except (OSError, ValueError, KeyError, TypeError) as error:
        print(f"Skipping unreadable benchmark history: {error}", file=sys.stderr)
        medians = {}

    try:
        summary, failed = compare(load_scores(args.parent), load_scores(args.candidate), medians)
    except (OSError, ValueError, KeyError, TypeError) as error:
        parser.error(str(error))

    print(summary)
    if summary_path := os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(summary_path, "a", encoding="utf-8") as f:
            print(summary, file=f)
    if output_path := os.environ.get("GITHUB_OUTPUT"):
        with open(output_path, "a", encoding="utf-8") as f:
            print("valid=true", file=f)
    return int(failed)


if __name__ == "__main__":
    sys.exit(main())
