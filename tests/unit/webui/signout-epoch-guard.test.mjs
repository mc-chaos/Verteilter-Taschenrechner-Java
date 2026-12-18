// Tests for services/webui/app.js: the epoch guard must also cover the
// sign-out paths that do not go through showSignedOut, and it must not be
// undone by a late answer of the old session.
//
// Findings from the TASK-107 review covered here:
//   F1 -- showSignedIn sets signedIn and awaits loadCsrf without re-checking
//         the epoch or signedIn afterwards; a sign-out during that await can
//         be followed by a restarted poll and a history load.
//   F2 -- loadCsrf writes the CSRF token unconditionally and can restore the
//         token of the old session after resetInMemoryTokens.
//   F4 -- the logout submit sets signedIn = false but does not bump the epoch
//         itself; a late answer survives if the navigation does not happen.
//
// Same setup as signout-resets-form-and-stale-responses.test.mjs: no
// JavaScript unit-test framework, only Node's built-in test runner and
// assertion module:
//
//   node --test tests/unit/webui/signout-epoch-guard.test.mjs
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
  const calls = { csrf: 0, calculate: 0, results: 0, history: 0 };

  const session = opts.session || function () {
    return jsonResponse(200, { subject: "user1" });
  };
  const csrf = opts.csrf || function () {
    return jsonResponse(200, { headerName: "X-CSRF-Token", token: "tok" });
  };
  const history = opts.history || function () {
    return jsonResponse(200, []);
  };
  const results = opts.results || function () {
    return jsonResponse(200, { status: "done", result: 5 });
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
      if (url === "/api/session") return session();
      if (url === "/api/csrf") {
        calls.csrf += 1;
        return csrf(calls.csrf);
      }
      if (url === "/api/calculate") {
        calls.calculate += 1;
        return jsonResponse(200, { correlationId: "corr-1" });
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
    appSource + "\n;globalThis.__calculate = calculate;",
    context,
  );

  return { context, element, tbody, intervals, calls };
}

// Runs the real logout submit handler. The form navigation is a no-op stub:
// the test models the case in which the page does not navigate away.
async function submitLogout(app) {
  await app.element("logout-form").listeners.submit({ preventDefault() {} });
}

test("a sign-out during the CSRF load of the sign-in does not restart polling or load the history", async function () {
  const csrfAnswer = deferred();
  const app = boot({
    csrf(call) {
      // The first load is the one showSignedIn awaits; after the sign-out
      // there is no session left, so every later answer is a 401.
      if (call === 1) return csrfAnswer.promise;
      return jsonResponse(401, {});
    },
  });
  await flush();

  assert.equal(
    app.element("sign-in").hidden,
    true,
    "precondition: the sign-in is in progress",
  );
  assert.equal(app.calls.csrf, 1, "precondition: the CSRF load is still waiting");

  await submitLogout(app);
  assert.equal(
    app.element("sign-in").hidden,
    false,
    "precondition: the sign-out happened while the CSRF load was waiting",
  );

  // The late answer of the old session arrives after the sign-out (F1).
  csrfAnswer.resolve(jsonResponse(200, { headerName: "X-CSRF-Token", token: "stale" }));
  await flush();

  assert.equal(
    app.intervals.length,
    0,
    "a sign-out during the CSRF load must not restart the session polling",
  );
  assert.equal(
    app.calls.history,
    0,
    "a sign-out during the CSRF load must not load the history of the old session",
  );
});

test("a late CSRF answer of the old session is not kept after the sign-out", async function () {
  const csrfAnswer = deferred();
  const app = boot({
    csrf(call) {
      if (call === 1) return csrfAnswer.promise;
      return jsonResponse(401, {});
    },
  });
  await flush();
  await submitLogout(app);

  // The old session's CSRF answer arrives after resetInMemoryTokens (F2).
  csrfAnswer.resolve(jsonResponse(200, { headerName: "X-CSRF-Token", token: "stale" }));
  await flush();

  // A calculation after the sign-out must not ride on the restored token of
  // the old session; without a token it leads back to the sign-in instead.
  await app.context.__calculate("2", "3", "+");

  assert.equal(
    app.calls.calculate,
    0,
    "the stale CSRF token of the old session must not authorize a later request",
  );
});

test("the logout submit invalidates an in-flight result answer when the navigation does not happen", async function () {
  const lateResult = deferred();
  const app = boot({
    results() {
      return lateResult.promise;
    },
  });
  await flush();
  assert.equal(
    app.element("sign-in").hidden,
    true,
    "precondition: the user is signed in",
  );

  // A calculation starts; the result polling waits for the BFF.
  const pending = app.context.__calculate("2", "3", "+");
  await flush();

  // The user signs out, but the page stays (the navigation fails) (F4).
  await submitLogout(app);

  // The delayed answer of the old session now arrives.
  lateResult.resolve(jsonResponse(200, { status: "done", result: 5 }));
  await pending;
  await flush();

  assert.equal(
    app.element("result-area").textContent,
    "",
    "a late result answer after the logout submit must not refill the result area",
  );
});
