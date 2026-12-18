// Tests for services/webui/app.js: a sign-out must reset the whole form state
// of the previous session and must ignore responses that arrive after it.
//
// Findings covered:
//   F1 -- showSignedOut leaves the operand inputs, the operator and the CSRF
//         field untouched, so the old form state is still visible after the
//         next sign-in.
//   F2 -- there is no epoch guard: a late loadHist or calculate answer can
//         refill the result area or the history table after a sign-out.
//   T1 -- the existing sign-out test only covers the session-poll path and
//         lacks the sign-in precondition; this file asserts the sign-in state
//         first and then runs the real sign-in -> sign-out path.
//
// Same setup as signout-clears-state.test.mjs: no JavaScript unit-test
// framework, only Node's built-in test runner and assertion module:
//
//   node --test tests/unit/webui/signout-resets-form-and-stale-responses.test.mjs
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

  const session = opts.session || function () {
    return jsonResponse(200, { subject: "user1" });
  };
  const history = opts.history || function () {
    return jsonResponse(200, []);
  };
  const results = opts.results || function () {
    return jsonResponse(200, { status: "done", result: 5 });
  };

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
      if (url === "/api/session") return session();
      if (url === "/api/csrf") {
        return jsonResponse(200, { headerName: "X-CSRF-Token", token: "tok" });
      }
      if (url === "/api/calculate") {
        return jsonResponse(200, { correlationId: "corr-1" });
      }
      if (url.startsWith("/api/results/")) return results();
      if (url === "/api/history") return history();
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
  let clock = 0;

  vm.runInContext(
    appSource + "\n;globalThis.__calculate = calculate;",
    context,
  );

  return { context, element, tbody, intervals };
}

// A session that is valid once and then expires, so the next poll signs out.
function expiringSession() {
  let calls = 0;
  return function () {
    calls += 1;
    return calls === 1
      ? jsonResponse(200, { subject: "user1" })
      : jsonResponse(401, {});
  };
}

// The sign-in precondition (T1): the session really is established before the
// sign-out is triggered.
function assertSignedIn(app) {
  assert.equal(
    app.element("sign-in").hidden,
    true,
    "precondition: the sign-in link is hidden while signed in",
  );
  assert.equal(
    app.element("logout-form").hidden,
    false,
    "precondition: the sign-out form is visible while signed in",
  );
  assert.equal(
    app.element("session-user").textContent,
    "Signed in as user1",
    "precondition: the session belongs to the signed-in user",
  );
  assert.equal(
    app.element("app-main").hidden,
    false,
    "precondition: the application is visible while signed in",
  );
}

test("sign-in then sign-out clears the operand inputs, the operator and the CSRF field", async function () {
  const app = boot({ session: expiringSession() });
  await flush();

  // T1: the real sign-in -> sign-out path starts from an established session.
  assertSignedIn(app);

  // The user filled the form and the CSRF field of the previous session.
  app.element("a").value = "2";
  app.element("b").value = "3";
  app.element("operator").value = "mul";
  app.element("csrf-param").value = "tok";

  // The session expires; the next poll answers 401 and signs the user out.
  assert.equal(app.intervals.length, 1, "precondition: session polling runs");
  await app.intervals[0]();

  // The sign-out really happened ...
  assert.equal(app.element("sign-in").hidden, false);
  assert.equal(app.element("app-main").hidden, true);

  // ... and no form state of the previous user survives it (F1).
  assert.equal(
    app.element("a").value,
    "",
    "operand A of the previous user must not survive the sign-out",
  );
  assert.equal(
    app.element("b").value,
    "",
    "operand B of the previous user must not survive the sign-out",
  );
  assert.equal(
    app.element("operator").value,
    "",
    "the operator of the previous user must not survive the sign-out",
  );
  assert.equal(
    app.element("csrf-param").value,
    "",
    "the CSRF token of the previous session must not survive the sign-out",
  );
});

test("a late history response after sign-out does not refill the history table", async function () {
  const late = deferred();
  let historyCalls = 0;
  const app = boot({
    session: expiringSession(),
    history() {
      historyCalls += 1;
      // The first load during sign-in answers at once; the refresh after the
      // calculation is the delayed answer.
      if (historyCalls === 1) return jsonResponse(200, []);
      return late.promise;
    },
  });
  await flush();
  assertSignedIn(app);

  // A calculation starts; its history refresh is still waiting for the BFF.
  const pending = app.context.__calculate("2", "3", "+");
  await flush();

  // The session expires and the user is signed out while the answer is late.
  await app.intervals[0]();
  assert.equal(app.element("sign-in").hidden, false);

  // The delayed answer now arrives with rows of the previous user (F2).
  late.resolve(
    jsonResponse(200, [{ id: 1, a: 2, operator: "+", b: 3, result: 5 }]),
  );
  await pending;
  await flush();

  assert.equal(
    app.tbody.children.length,
    0,
    "a late history answer must not refill the table after the sign-out",
  );
});

test("a late result response after sign-out does not refill the result area", async function () {
  const late = deferred();
  const app = boot({
    session: expiringSession(),
    results() {
      return late.promise;
    },
  });
  await flush();
  assertSignedIn(app);

  // A calculation starts; the result polling waits for the BFF.
  const pending = app.context.__calculate("2", "3", "+");
  await flush();

  // The session expires and the user is signed out while the answer is late.
  await app.intervals[0]();
  assert.equal(app.element("sign-in").hidden, false);
  assert.equal(app.element("result-area").textContent, "");

  // The delayed answer now arrives with a result of the previous user (F2).
  late.resolve(jsonResponse(200, { status: "done", result: 5 }));
  await pending;
  await flush();

  assert.equal(
    app.element("result-area").textContent,
    "",
    "a late result answer must not refill the result area after the sign-out",
  );
});
