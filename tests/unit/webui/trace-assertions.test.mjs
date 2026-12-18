// Negative test for the WebUI trace tag: a malformed or missing
// <meta name="traceparent"> must not produce an OTLP span with an invalid
// trace context.
//
// The project has no JavaScript unit-test framework (no package.json, no
// jest/vitest). This test therefore uses only Node's built-in test runner and
// assertion module and installs nothing:
//
//   node --test tests/unit/webui/trace-assertions.test.mjs
//
// otel.js is a plain browser script, so it runs in a vm context with a
// minimal DOM double and a fetch double that records the OTLP export.
import { test } from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import vm from "node:vm";

const otelSource = fs.readFileSync(
  new URL("../../../services/webui/otel.js", import.meta.url),
  "utf8",
);

function boot(metaContent) {
  const meta = metaContent === null
    ? null
    : { getAttribute: () => metaContent };
  const exported = [];
  const fetch = async (url, options = {}) => {
    if (url === "/api/otlp-token") {
      return { status: 200, ok: true, json: async () => ({ token: "t", expires_in: 300 }) };
    }
    if (url === "/api/csrf") {
      return { status: 200, ok: true, json: async () => ({ headerName: "X", token: "c" }) };
    }
    if (url === "/otlp/v1/traces") {
      exported.push(JSON.parse(options.body));
      return { status: 200, ok: true, json: async () => ({}) };
    }
    throw new Error(`unexpected fetch: ${url}`);
  };
  const context = vm.createContext({
    console,
    document: {
      querySelector: (selector) => (selector === 'meta[name="traceparent"]' ? meta : null),
    },
    window: {},
    crypto: { randomUUID: () => "00000001-0000-4000-8000-000000000000" },
    fetch,
    setTimeout: (fn, delay) => {
      if ((delay || 0) <= 1000) queueMicrotask(fn);
      return 0;
    },
  });
  vm.runInContext(otelSource, context);
  return { context, exported };
}

async function exportedSpans(metaContent) {
  const app = boot(metaContent);
  app.context.window.sendCalculateSpan("corr-1");
  await new Promise((resolve) => setImmediate(resolve));
  await new Promise((resolve) => setImmediate(resolve));
  return app.exported.flatMap((body) =>
    (body.resourceSpans || []).flatMap((rs) =>
      (rs.scopeSpans || []).flatMap((ss) => ss.spans || []),
    ),
  );
}

test("a malformed traceparent exports no span", async () => {
  assert.deepEqual(await exportedSpans("not-a-traceparent"), []);
});

test("a missing traceparent exports no span", async () => {
  assert.deepEqual(await exportedSpans(null), []);
});
