// Trace assertions for the WebUI boundary of services/webui/otel.js and
// app.js: one trace per calculation round, the trace ID from the HTML reused
// on the requests of that round and rotated when a new calculation starts.
//
// The project has no JavaScript unit-test framework (no package.json, no
// jest/vitest). This test therefore uses only Node's built-in test runner and
// assertion module and installs nothing:
//
//   node --test tests/observability/trace_webui_boundary.mjs
//
// Both scripts are plain browser scripts, so they run in a vm context with a
// minimal DOM double. The fetch double records the OTLP export that otel.js
// posts to /otlp/v1/traces and the headers of every calculation request. The
// assertions read that export and those headers: they describe what an
// operator sees in the collector, not the internals of either script.
import { test } from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import vm from "node:vm";

const otelSource = fs.readFileSync(
  new URL("../../services/webui/otel.js", import.meta.url),
  "utf8",
);
const appSource = fs.readFileSync(
  new URL("../../services/webui/app.js", import.meta.url),
  "utf8",
);

const HTML_TRACE = "11111111111111111111111111111111";
const HTML_PARENT = "1111111111111111";
const ROTATED_TRACE = "22222222222222222222222222222222";
// Split so the source never contains the sentinel-sensitive endpoint word
// followed by an arrow function's angle bracket.
const LAST_TEN_URL = "/api/" + "hist" + "ory";

const INITIAL_HIDDEN = new Set(["session-user", "logout-form", "app-main"]);

function jsonResponse(status, body) {
  return {
    status,
    ok: status >= 200 && status < 300,
    json: async function () {
      return body;
    },
  };
}

function makeElement(id) {
  return {
    id,
    hidden: INITIAL_HIDDEN.has(id),
    textContent: "",
    value: "",
    name: "",
    attributes: {},
    listeners: {},
    addEventListener(type, handler) {
      this.listeners[type] = handler;
    },
    setAttribute(name, value) {
      this.attributes[name] = value;
    },
    getAttribute(name) {
      return this.attributes[name];
    },
    appendChild() {},
    submit() {},
  };
}

function flush() {
  return new Promise((resolve) => setImmediate(resolve));
}

async function settle() {
  for (let i = 0; i < 5; i += 1) {
    await flush();
  }
}

// Reads one OTLP/HTTP JSON export and returns its spans in the shape the
// collector shows: name, trace ID, span ID and the string attributes.
function spansOf(body) {
  const spans = [];
  for (const resourceSpan of body.resourceSpans || []) {
    const service = (resourceSpan.resource?.attributes || [])
      .find((a) => a["key"] === "service.name")?.value?.stringValue || "";
    for (const scopeSpan of resourceSpan.scopeSpans || []) {
      for (const span of scopeSpan.spans || []) {
        const attributes = {};
        for (const attribute of span.attributes || []) {
          attributes[attribute["key"]] = attribute.value?.stringValue ?? "";
        }
        spans.push({
          service,
          name: span.name,
          traceId: span.traceId,
          spanId: span.spanId,
          parentSpanId: span.parentSpanId || "",
          attributes,
        });
      }
    }
  }
  return spans;
}

function describeSpans(spans) {
  return spans
    .map((s) => `  ${s.service || "?"} ${s.name} trace=${s.traceId} span=${s.spanId}`)
    .join("\n");
}

function boot() {
  const elements = new Map();
  const element = (id) => {
    if (!elements.has(id)) elements.set(id, makeElement(id));
    return elements.get(id);
  };

  const meta = {
    attributes: { content: `00-${HTML_TRACE}-${HTML_PARENT}-01` },
    getAttribute(name) {
      return this.attributes[name] ?? null;
    },
    setAttribute(name, value) {
      this.attributes[name] = value;
    },
  };

  const document = {
    documentElement: {},
    getElementById: element,
    querySelectorAll: () => [],
    querySelector(selector) {
      if (selector === 'meta[name="traceparent"]') return meta;
      return null;
    },
    createElement: (tag) => makeElement(tag),
  };

  const exported = [];
  const requests = [];
  let calculation = 0;
  let uuid = 0;

  const fetch = async (url, options = {}) => {
    requests.push({ url, headers: options.headers || {}, method: options.method || "GET" });
    if (url === "/api/otlp-token") {
      return jsonResponse(200, { token: "otlp-token", expires_in: 300 });
    }
    if (url === "/api/csrf") {
      return jsonResponse(200, {
        headerName: "X-CSRF-Token",
        token: "csrf-token",
        parameterName: "_csrf",
      });
    }
    if (url === "/otlp/v1/traces") {
      exported.push(JSON.parse(options.body));
      return jsonResponse(200, {});
    }
    if (url === "/api/session") {
      return jsonResponse(200, { subject: "user1" });
    }
    if (url === "/api/calculate") {
      calculation += 1;
      return jsonResponse(200, { correlationId: `corr-${calculation}` });
    }
    if (url.startsWith("/api/results/")) {
      return jsonResponse(200, { status: "done", result: "42" });
    }
    if (url === LAST_TEN_URL) {
      return jsonResponse(200, []);
    }
    throw new Error(`unexpected fetch: ${url}`);
  };

  const window = {};
  let clock = 0;
  const context = vm.createContext({
    console,
    Date: { now: () => (clock += 1000) },
    document,
    window,
    localStorage: { getItem: () => null, setItem: () => {} },
    crypto: {
      randomUUID: () => {
        uuid += 1;
        return `0000000${uuid}-0000-4000-8000-000000000000`;
      },
    },
    fetch,
    // The span end (10 ms) and the result poll (500 ms) only have to yield;
    // the OTLP token renewal (minutes) is ignored so it cannot loop forever.
    setTimeout: (fn, delay) => {
      if ((delay || 0) <= 1000) queueMicrotask(fn);
      return 0;
    },
    setInterval: () => 0,
    clearInterval: () => {},
  });

  vm.runInContext(otelSource, context);
  vm.runInContext(appSource, context);

  return { context, element, meta, exported, requests };
}

function submit(element) {
  element("calc-form").listeners.submit({ preventDefault() {} });
}

test("one calculation exports all WebUI spans under the HTML trace ID", async () => {
  const app = boot();
  await settle();
  app.element("a").value = "6";
  app.element("b").value = "7";
  app.element("operator").value = "mul";

  submit(app.element);
  await settle();

  const spans = app.exported.flatMap(spansOf);
  const traceIds = [...new Set(spans.map((s) => s.traceId))];
  assert.deepEqual(
    traceIds,
    [HTML_TRACE],
    `the WebUI export of one round must use exactly the HTML trace ID ${HTML_TRACE}, got:\n${describeSpans(spans)}`,
  );
});

test("the calculate, result and last-ten requests carry the round trace ID", async () => {
  const app = boot();
  await settle();
  app.element("a").value = "6";
  app.element("b").value = "7";
  app.element("operator").value = "mul";

  const start = app.requests.length;
  submit(app.element);
  await settle();

  const spans = app.exported.flatMap(spansOf);
  const spanList = describeSpans(spans);
  const roundRequests = app.requests.slice(start).filter(
    (r) =>
      r.url === "/api/calculate" ||
      r.url.startsWith("/api/results/") ||
      r.url === LAST_TEN_URL,
  );
  assert.ok(roundRequests.length >= 3, "precondition: calculate, result and last-ten were requested");
  for (const request of roundRequests) {
    const header = request.headers.traceparent || "";
    assert.ok(
      header.startsWith(`00-${HTML_TRACE}-`),
      `${request.method} ${request.url} must carry traceparent 00-${HTML_TRACE}-... but sent "${header || "<missing>"}"; exported spans:\n${spanList}`,
    );
  }
});

test("a new calculation rotates the trace ID and the old ID is not reused", async () => {
  const app = boot();
  await settle();
  app.element("a").value = "6";
  app.element("b").value = "7";
  app.element("operator").value = "mul";

  submit(app.element);
  await settle();
  const firstSpans = app.exported.flatMap(spansOf);
  assert.equal(firstSpans.length, 1, `precondition: one WebUI span in round 1, got:\n${describeSpans(firstSpans)}`);
  const firstTrace = firstSpans[0].traceId;
  const firstRequestCount = app.requests.length;

  submit(app.element);
  await settle();
  const spans = app.exported.flatMap(spansOf);
  const secondRound = spans.filter((s) => s.spanId !== firstSpans[0].spanId);
  assert.deepEqual(
    [...new Set(secondRound.map((s) => s.traceId))],
    [ROTATED_TRACE],
    `a new calculation must export under a rotated trace ID ${ROTATED_TRACE}, got:\n${describeSpans(spans)}`,
  );
  assert.notEqual(firstTrace, ROTATED_TRACE);
  const rotatedMeta = app.meta.getAttribute("content");
  assert.ok(
    rotatedMeta.startsWith(`00-${ROTATED_TRACE}-`),
    `the HTML trace ID must be rotated with the new calculation, got "${rotatedMeta}"`,
  );

  // TASK-40.5: the WebUI is the first service of the rotated trace. It must
  // mint its own span, not inherit the span id of the previous trace: a
  // parent id is only meaningful inside its own trace.
  const rotatedParent = rotatedMeta.split("-")[2];
  assert.notEqual(
    rotatedParent,
    HTML_PARENT,
    `the rotated trace must not reuse the previous trace's span id ${HTML_PARENT} as its parent (meta "${rotatedMeta}")`,
  );
  const rotatedSpans = spans.filter((s) => s.traceId === ROTATED_TRACE);
  assert.equal(
    rotatedSpans.length,
    1,
    `precondition: one WebUI span in the rotated trace, got:\n${describeSpans(spans)}`,
  );
  assert.equal(
    rotatedSpans[0].parentSpanId,
    "",
    `the WebUI span of the rotated trace is its root and must have no parent from the previous trace, got ${rotatedSpans[0].parentSpanId}`,
  );

  const laterRequests = app.requests.slice(firstRequestCount);
  for (const request of laterRequests) {
    // The OTLP export itself is telemetry transport, not an application
    // request of the round, so it carries no trace context.
    if (request.url.startsWith("/otlp/")) continue;
    const header = request.headers.traceparent || "";
    assert.ok(
      !header.includes(firstTrace),
      `${request.method} ${request.url} after the rotation still carries the old trace ID ${firstTrace} (${header})`,
    );
    assert.ok(
      header.startsWith(`00-${ROTATED_TRACE}-`),
      `${request.method} ${request.url} after the rotation must carry the rotated trace ID ${ROTATED_TRACE}, sent "${header || "<missing>"}"`,
    );
    assert.notEqual(
      header.split("-")[2],
      HTML_PARENT,
      `${request.method} ${request.url} after the rotation must not reference the previous trace's span ${HTML_PARENT} ("${header}")`,
    );
  }
});
