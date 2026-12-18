// Test for the WebUI trace tag: the OTLP span that otel.js exports for a
// calculation carries the trace ID from the HTML meta tag injected by nginx.
//
// The project has no JavaScript unit-test framework (no package.json, no
// jest/vitest). This test therefore uses only Node's built-in test runner and
// assertion module and installs nothing:
//
//   node --test tests/unit/webui/trace-tag.test.mjs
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

const HTML_TRACE = "11111111111111111111111111111111";
const HTML_PARENT = "1111111111111111";

function boot() {
  const meta = {
    attributes: { content: `00-${HTML_TRACE}-${HTML_PARENT}-01` },
    getAttribute(name) {
      return this.attributes[name] ?? null;
    },
  };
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
    // Only the 10 ms span end has to run; the token renewal is ignored.
    setTimeout: (fn, delay) => {
      if ((delay || 0) <= 1000) queueMicrotask(fn);
      return 0;
    },
  });
  vm.runInContext(otelSource, context);
  return { context, exported };
}

test("the exported calculate span carries the HTML trace ID", async () => {
  const app = boot();
  app.context.window.sendCalculateSpan("corr-1");
  await new Promise((resolve) => setImmediate(resolve));
  await new Promise((resolve) => setImmediate(resolve));

  const spans = app.exported.flatMap((body) =>
    (body.resourceSpans || []).flatMap((rs) =>
      (rs.scopeSpans || []).flatMap((ss) => ss.spans || []),
    ),
  );
  assert.equal(spans.length, 1, "exactly one WebUI span is exported");
  assert.equal(
    spans[0].traceId,
    HTML_TRACE,
    "the exported span must carry the trace ID from the HTML meta tag",
  );
});
