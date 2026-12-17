// Tests for services/webui/app.js: an expired session (HTTP 401) during the
// result polling and the history refresh.
//
// The project has no JavaScript unit-test framework (no package.json, no
// jest/vitest). This test therefore uses only Node's built-in test runner and
// assertion module and installs nothing:
//
//   node --test tests/unit/webui/result-polling.test.mjs
//
// app.js is a plain browser script, so it runs in a vm context with a minimal
// DOM double. The double records what a user would see (hidden elements,
// result text); the assertions check that user-visible outcome, not the
// internals of the fix.
import { test } from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import vm from "node:vm";

const appSource = fs.readFileSync(
  new URL("../../../services/webui/app.js", import.meta.url),
  "utf8",
);

// Elements that index.html renders hidden before the session is known.
const INITIAL_HIDDEN = new Set(["session-user", "logout-form", "app-main"]);

function jsonResponse(status, body) {
  return {
    status,
    ok: status >= 200 && status < 300,
    json: async () => body,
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

// Lets every pending promise and the immediate timer stub settle.
function flush() {
  return new Promise((resolve) => setImmediate(resolve));
}

function boot({
  session = () => jsonResponse(200, { subject: "user1" }),
  csrf = () => jsonResponse(200, { headerName: "X-CSRF-Token", token: "tok" }),
  calculate = () => jsonResponse(200, { correlationId: "corr-1" }),
  results = () => jsonResponse(401, {}),
  history = function () { return jsonResponse(200, []); },
} = {}) {
  const elements = new Map();
  const element = (id) => {
    if (!elements.has(id)) elements.set(id, makeElement(id));
    return elements.get(id);
  };

  const calls = { results: 0, history: 0 };
  const fetch = async (url) => {
    if (url === "/api/session") return session();
    if (url === "/api/csrf") return csrf();
    if (url === "/api/calculate") return calculate();
    if (url.startsWith("/api/results/")) {
      calls.results += 1;
      return results(calls.results);
    }
    if (url === "/api/history") {
      calls.history += 1;
      return history(calls.history);
    }
    throw new Error(`unexpected fetch: ${url}`);
  };

  const document = {
    documentElement: {},
    getElementById: element,
    querySelectorAll: () => [],
    querySelector: () => null,
    createElement: (tag) => makeElement(tag),
  };

  // The five-second poll deadline is wall-clock based; a deterministic clock
  // keeps the red run fast and the poll count reproducible.
  let clock = 0;
  const context = vm.createContext({
    console,
    Date: { now: () => (clock += 1000) },
    document,
    window: {},
    localStorage: { getItem: () => null, setItem: () => {} },
    fetch,
    // The polling delay only has to yield, not to waste five real seconds.
    setTimeout: (fn) => {
      queueMicrotask(fn);
      return 0;
    },
    setInterval: () => 0,
    clearInterval: () => {},
  });

  vm.runInContext(
    `${appSource}\n;globalThis.__calculate = calculate;`,
    context,
  );

  return { context, elements, calls, element };
}

test("result polling stops on 401 and leads back to sign-in", async () => {
  const app = boot();
  await flush();
  assert.equal(
    app.element("app-main").hidden,
    false,
    "precondition: the session is signed in",
  );
  assert.equal(
    app.element("sign-in").hidden,
    true,
    "precondition: the sign-in link is hidden while signed in",
  );

  await app.context.__calculate("2", "3", "+");

  assert.equal(
    app.calls.results,
    1,
    "a 401 from /api/results must stop the polling loop",
  );
  assert.equal(
    app.element("sign-in").hidden,
    false,
    "a 401 must lead the user back to sign-in",
  );
  const shown = app.element("result-area").textContent;
  assert.notEqual(
    shown,
    "calculation not answered",
    "an expired session must not be reported as a timeout",
  );
  assert.ok(
    !shown.startsWith("Error"),
    `an expired session must not be reported as an error, got: ${shown}`,
  );
});

test("a 401 while refreshing the history leads back to sign-in", async () => {
  const app = boot({
    results: () => jsonResponse(200, { status: "done", result: 5 }),
    history(n) {
      return n === 1 ? jsonResponse(200, []) : jsonResponse(401, {});
    },
  });
  await flush();
  assert.equal(
    app.element("sign-in").hidden,
    true,
    "precondition: the sign-in link is hidden while signed in",
  );

  await app.context.__calculate("2", "3", "+");

  assert.equal(
    app.calls.history,
    2,
    "precondition: the history is refreshed after the result",
  );
  assert.equal(
    app.element("sign-in").hidden,
    false,
    "a 401 from /api/history must lead back to sign-in",
  );
});
