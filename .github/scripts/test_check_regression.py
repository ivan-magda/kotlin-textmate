import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest


def jmh(grammar, score):
    return {
        "benchmark": "TokenizerBenchmark.tokenizeFile",
        "params": {"grammar": grammar},
        "mode": "avgt",
        "primaryMetric": {"score": score, "scoreUnit": "ms/op"},
    }


def entry(sha, value):
    return {
        "commit": {"id": sha},
        "benches": [{
            "name": 'TokenizerBenchmark.tokenizeFile ( {"grammar":"javascript"} )',
            "value": value,
            "unit": "ms/op",
        }],
    }


class RegressionCheckTest(unittest.TestCase):
    def check(self, parent, candidate, history=None):
        with tempfile.TemporaryDirectory() as tmp:
            directory = Path(tmp)
            (directory / "parent.json").write_text(json.dumps(parent))
            (directory / "candidate.json").write_text(json.dumps(candidate))
            if history is not None:
                data = {"entries": {"KotlinTextMate Benchmark": history}}
                (directory / "data.js").write_text("window.BENCHMARK_DATA = " + json.dumps(data))
            output = directory / "output"
            output.touch()
            result = subprocess.run(
                [
                    sys.executable, Path(__file__).with_name("check_regression.py").resolve(),
                    "parent.json", "candidate.json", "--sha", "current", "--history", "data.js",
                ],
                cwd=tmp,
                env={**os.environ, "GITHUB_STEP_SUMMARY": "summary", "GITHUB_OUTPUT": "output"},
                capture_output=True,
                text=True,
            )
            return result, output.read_text().strip()

    def test_reruns_cannot_shift_the_window_or_fail_a_slow_runner(self):
        # The 19 prior scores have median 100. Including attempts or filtering
        # after truncation would remove two 100s and shift the median to 125.
        history = [entry(str(i), 100 if i < 10 else 125) for i in range(19)]
        history.extend([entry("current", 160), entry("current", 162)])
        result, _ = self.check([jmh("javascript", 160)], [jmh("javascript", 163)], history)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("100.00", result.stdout)

    def test_gate_matches_grammar_and_fails_only_above_twenty_percent_without_history(self):
        parent = [jmh("javascript", 1000), jmh("json", 10)]
        for score, expected in [(1200, 0), (1201, 1)]:
            with self.subTest(score=score):
                result, output = self.check(parent, [jmh("json", 10), jmh("javascript", score)])
                self.assertEqual(result.returncode, expected, result.stderr)
                self.assertEqual(output, "valid=true")

    def test_incomplete_or_invalid_pairs_are_errors(self):
        js = jmh("javascript", 1000)
        for candidate in [[], [jmh("json", 10)], [js, js], [jmh("javascript", float("nan"))]]:
            with self.subTest(candidate=candidate):
                result, output = self.check([js], candidate)
                self.assertEqual(result.returncode, 2, result.stdout)
                self.assertEqual(output, "")


if __name__ == "__main__":
    unittest.main()
