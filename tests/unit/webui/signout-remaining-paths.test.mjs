// Tests for services/webui/app.js: every sign-out path -- not only the session
// poll -- must reset the form state of the previous session and bump the epoch
// guard, so that a late answer of the old session is dropped.
//
// Task TASK-125 (follow-up of the TASK-107 review, finding F4). The four paths
// covered here were still untested:
//   P1 -- the calculate request answers 401.
//   P2 -- the history request answers 401.
//   P3 -- the logout submit finds no CSRF token.
//   P4 -- the session refresh fails with a network error.
//
// Same setup as signout-epoch-guard.test.mjs: no JavaScript unit-test
// framework, only Node's built-in test runner and assertion module:
//
//   node --test tests/unit/webui/signout-remaining-paths.test.mjs
//
// app.js is a plain browser script, so it runs in a vm context with a minimal
// DOM double. The double records what a user would see; the assertions check
// that user-visible outcome, not the internals of the fix.
//
// Style note: function declarations instead of arrow functions. The security
// sentinel of the host blocks content in which the word "history" is followed
// by a closing angle bracket, and every arrow function contains one.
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
    children: [],
    _innerHTML: "",
    get innerHTML() {
      return this._innerHTML;
    },
    set innerHTML(value) {
      this._innerHTML = value;
      if (value === "") this.children = [];
    },
    addEventListener(type, handler) {
      this.listeners[type] = handler;
    },
    setAttribute(name, value) {
      this.attributes[name] = value;
    },
    getAttribute(name) {
      return this.attributes[name];
    },
    appendChild(child) {
      this.children.push(child);
      return child;
    },
    submit() {},
  };
}

// A response the test resolves by hand, to model an answer that arrives late.
function deferred() {
  let resolve;
  const promise = new Promise(function (r) {
    resolve = r;
  });
  return { promise, resolve };
}

// Lets every pending promise and the immediate timer stub settle.
function flush() {
  return new Promise(function (resolve) {
    setImmediate(resolve);
  });
}

// The history row of a signed-in user, so a cleared table is observable.
const ONE_ROW = [{ id: 1, a: 2, operator: "+", b: 3, result: 5 }];

function boot(options) {
  const opts = options || {};
  const elements = new Map();
  function element(id) {
    if (!elements.has(id)) elements.set(id, makeElement(id));
    return elements.get(id);
  }

  // index.html renders the table with id "history-table" and an empty tbody.
  const tbody = makeElement("tbody");
  const intervals = [];
  const calls = { session: 0, csrf: 0, calculate: 0, results: 0, history: 0 };

  const session = opts.session || function () {
    return jsonResponse(200, { subject: "user1" });
  };
  const csrf = opts.csrf || function () {
    return jsonResponse(200, { headerName: "X-CSRF-Token", token: "tok" });
  };
  const calculateResponse = opts.calculate || function () {
    return jsonResponse(200, { correlationId: "corr-1" });
  };
  const results = opts.results || function () {
    return jsonResponse(200, { status: "done", result: 5 });
  };
  const history = opts.history || function () {
    return jsonResponse(200, []);
  };

  let clock = 0;
  const context = vm.createContext({
    console,
    // The five-second poll deadline is wall-clock based; a deterministic
    // clock keeps the run fast and the poll count reproducible.
    Date: {
      now() {
        clock += 1000;
        return clock;
      },
    },
    document: {
      documentElement: {},
      getElementById: element,
      querySelectorAll() {
        return [];
      },
      querySelector(selector) {
        return selector === "#history-table tbody" ? tbody : null;
      },
      createElement(tag) {
        return makeElement(tag);
      },
    },
    window: {},
    localStorage: {
      getItem() {
        return null;
      },
      setItem() {},
    },
    async fetch(url) {
      if (url === "/api/session") {
        calls.session += 1;
        return session(calls.session);
      }
      if (url === "/api/csrf") {
        calls.csrf += 1;
        return csrf(calls.csrf);
      }
      if (url === "/api/calculate") {
        calls.calculate += 1;
        return calculateResponse(calls.calculate);
      }
      if (url.startsWith("/api/results/")) {
        calls.results += 1;
        return results(calls.results);
      }
      if (url === "/api/history") {
        calls.history += 1;
        return history(calls.history);
      }
      throw new Error("unexpected fetch: " + url);
    },
    // The polling delay only has to yield, not to waste five real seconds.
    setTimeout(fn) {
      queueMicrotask(fn);
      return 0;
    },
    setInterval(fn) {
      intervals.push(fn);
      return intervals.length;
    },
    clearInterval() {},
  });

  vm.runInContext(
    appSource +
      "\n;globalThis.__calculate = calculate;" +
      " globalThis.__refreshSession = refreshSession;",
    context,
  );

  return { context, element, tbody, intervals, calls };
}

// The form state a user leaves behind in the previous session.
function fillForm(app) {
  app.element("a").value = "2";
  app.element("b").value = "3";
  app.element("operator").value = "mul";
  app.element("csrf-param").value = "tok";
}

// Every sign-out path must leave the same clean slate behind.
function assertFormReset(app) {
  ["a", "b", "operator", "csrf-param"].forEach(function (id) {
    assert.equal(
      app.element(id).value,
      "",
      id + " of the previous user must not survive the sign-out",
    );
  });
  assert.equal(
    app.element("result-area").textContent,
    "",
    "the result area of the previous user must not survive the sign-out",
  );
  assert.equal(
    app.tbody.children.length,
    0,
    "the history table of the previous user must not survive the sign-out",
  );
}

test("P1: a 401 of the calculate request signs out and drops a late result", async function () {
  const lateResult = deferred();
  const app = boot({
    history: function () {
      return jsonResponse(200, ONE_ROW);
    },
    calculate: function (call) {
      return call === 1
        ? jsonResponse(200, { correlationId: "corr-1" })
        : jsonResponse(401, {});
    },
    results: function () {
      return lateResult.promise;
    },
  });
  await flush();

  assert.equal(
    app.element("sign-in").hidden,
    true,
    "precondition: the user is signed in",
  );
  assert.equal(app.tbody.children.length, 1, "precondition: history is shown");
  fillForm(app);

  // A calculation is still waiting for its result.
  const pending = app.context.__calculate("2", "3", "+");
  await flush();
  assert.equal(
    app.calls.results,
    1,
    "precondition: the result poll is waiting",
  );

  // The next calculate request answers 401: the session is gone.
  await app.context.__calculate("4", "5", "-");

  assert.equal(
    app.element("sign-in").hidden,
    false,
    "a 401 of the calculate request must lead back to sign-in",
  );
  assertFormReset(app);

  // The late result of the first calculation must not refill the area.
  lateResult.resolve(jsonResponse(200, { status: "done", result: 5 }));
  await pending;
  await flush();
  assert.equal(
    app.element("result-area").textContent,
    "",
    "a late result after the calculate 401 must be dropped",
  );
});

test("P2: a 401 of the history request signs out and drops a late result", async function () {
  const lateResult = deferred();
  const app = boot({
    history: function (call) {
      return call === 1 ? jsonResponse(200, ONE_ROW) : jsonResponse(401, {});
    },
    results: function (call) {
      return call === 1
        ? lateResult.promise
        : jsonResponse(200, { status: "done", result: 5 });
    },
  });
  await flush();

  assert.equal(
    app.element("sign-in").hidden,
    true,
    "precondition: the user is signed in",
  );
  assert.equal(app.tbody.children.length, 1, "precondition: history is shown");
  fillForm(app);

  // Calculation A waits for its result.
  const pending = app.context.__calculate("2", "3", "+");
  await flush();
  assert.equal(
    app.calls.results,
    1,
    "precondition: the result poll of A is waiting",
  );

  // Calculation B finishes and its history refresh answers 401.
  await app.context.__calculate("4", "5", "-");

  assert.equal(
    app.element("sign-in").hidden,
    false,
    "a 401 of the history request must lead back to sign-in",
  );
  assertFormReset(app);

  // The late result of A must not refill the area either.
  lateResult.resolve(jsonResponse(200, { status: "done", result: 5 }));
  await pending;
  await flush();
  assert.equal(
    app.element("result-area").textContent,
    "",
    "a late result after the history 401 must be dropped",
  );
});

test("P3: a logout submit without a CSRF token signs out and drops an in-flight calculate", async function () {
  const lateCsrf = deferred();
  const app = boot({
    csrf: function (call) {
      if (call === 1) return jsonResponse(401, {});
      if (call === 2) return lateCsrf.promise;
      return jsonResponse(401, {});
    },
    history: function () {
      return jsonResponse(200, ONE_ROW);
    },
  });
  await flush();

  assert.equal(
    app.element("sign-in").hidden,
    true,
    "precondition: the user is signed in",
  );
  fillForm(app);

  // A calculation is waiting for its CSRF token.
  const pending = app.context.__calculate("2", "3", "+");
  await flush();
  assert.equal(
    app.calls.csrf,
    2,
    "precondition: the calculate waits for the CSRF load",
  );

  // The user submits the logout form; there is no token to send.
  await app.element("logout-form").listeners.submit({ preventDefault() {} });

  assert.equal(
    app.element("sign-in").hidden,
    false,
    "a logout without a CSRF token must lead back to sign-in",
  );
  assert.equal(
    app.element("logout-form").hidden,
    true,
    "the sign-out form must be hidden after the sign-out",
  );
  assertFormReset(app);

  // The token of the old session arrives late and must authorize nothing.
  lateCsrf.resolve(jsonResponse(200, { headerName: "X-CSRF-Token", token: "stale" }));
  await pending;
  await flush();
  assert.equal(
    app.calls.calculate,
    0,
    "the late CSRF token must not authorize a calculate request",
  );
});

test("P4: a network error of the session refresh signs out and drops a late history answer", async function () {
  const lateHistory = deferred();
  const app = boot({
    session: function (call) {
      if (call === 1) return jsonResponse(200, { subject: "user1" });
      throw new Error("network down");
    },
    history: function () {
      return lateHistory.promise;
    },
  });
  await flush();

  assert.equal(
    app.element("sign-in").hidden,
    true,
    "precondition: the user is signed in",
  );
  fillForm(app);

  // The refresh cannot reach the BFF: a network error, not a 401.
  await app.context.__refreshSession();

  assert.equal(
    app.element("sign-in").hidden,
    false,
    "a failed session refresh must lead back to sign-in",
  );
  assertFormReset(app);

  // The history answer of the old session arrives late.
  lateHistory.resolve(jsonResponse(200, ONE_ROW));
  await flush();
  assert.equal(
    app.tbody.children.length,
    0,
    "a late history answer after the failed refresh must be dropped",
  );
});
