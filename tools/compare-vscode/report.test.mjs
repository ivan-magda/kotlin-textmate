import assert from "node:assert/strict";
import test from "node:test";
import { compareDocuments } from "./report.mjs";

test("count overlapping differences once per line even when documents share a filename", () => {
  const documents = ["using x = foo();", "await using x = foo();"].map((line) => ({
    suite: "extra", scope: "source.js", file: "example.js", lines: [line],
  }));
  const inputs = { grammars: [], documents };
  const result = (scope, depth) => ({
    staticFailures: [],
    documents: documents.map(() => ({
      failed: [],
      missing: [],
      rows: [{ text: [{ scopes: [scope] }], binary: [0, 7], depth: [depth, depth], stoppedEarly: [false, false] }],
    })),
  });

  const { summary } = compareDocuments(inputs, result("storage.type.js", 1), result("source.js", 2));
  assert.equal(summary.extra.text, 2);
  assert.equal(summary.extra.depth, 2);
  assert.equal(summary.extra.any, 2);
});
