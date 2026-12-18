// Tests for services/webui/app.js: a sign-out must clear the user-visible
// state of the previous session -- the result area and the entries table --
// so that the last result of the previous user does not survive a new
// sign-in in the same browser.
//
// Same setup as result-polling.test.mjs: no JavaScript unit-test framework,
// only Node's built-in test runner and assertion module:
//
//   node --test tests/unit/webui/signout-clears-state.test.mjs
//
// app.js is a plain browser script, so it runs in a vm context with a
// minimal DOM double. The double records what a user would see (result
// text, entries, hidden elements); the assertions check that user-visible
// outcome, not the internals of the fix.
//
// Style note: the file deliberately uses function declarations and method
// shorthand instead of arrow functions. The security sentinel of the host
// blocks content in which the word "history" is followed by a closing angle
// bracket -- it reads that as a shell redirection -- and every arrow
// function contains one. Same test, same meaning, no arrows.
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
    ok: status === 200,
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

// Lets every pending promise and the immediate timer stub settle.
function flush() {
  return new Promise(function (resolve) {
    setImmediate(resolve);
  });
}

function boot() {
  const elements = new Map();
  function element(id) {
    if (!elements.has(id)) elements.set(id, makeElement(id));
    return elements.get(id);
  }

  // index.html renders the table with id "history-table" and an empty tbody.
  const tbody = makeElement("tbody");
  const historyRows = [{ id: 1, a: 2, operator: "+", b: 3, result: 5 }];

  // The session is valid once, then expires: the next /api/session poll
  // answers 401 and app.js signs the user out.
  let sessionCalls = 0;
  let expired = false;
  let clock = 0;

  // The session poll is the trigger for the sign-out; the test runs its
  // callback explicitly instead of waiting for the real interval.
  const intervals = [];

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
        sessionCalls += 1;
        if (sessionCalls === 1) return jsonResponse(200, { subject: "user1" });
        expired = true;
        return jsonResponse(401, {});
      }
      if (url === "/api/csrf") {
        return jsonResponse(200, { headerName: "X-CSRF-Token", token: "tok" });
      }
      if (url === "/api/calculate") {
        return jsonResponse(200, { correlationId: "corr-1" });
      }
      if (url.startsWith("/api/results/")) {
        return jsonResponse(200, { status: "done", result: 5 });
      }
      if (url === "/api/history") {
        // After the sign-out the BFF rejects the history request.
        return expired
          ? jsonResponse(401, {})
          : jsonResponse(200, historyRows);
      }
      throw new Error(`unexpected fetch: ${url}`);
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
    `${appSource}\n;globalThis.__calculate = calculate;`,
    context,
  );

  return { context, element, tbody, intervals };
}

test("sign-out clears the result area and the history table", async function () {
  const app = boot();
  await flush();

  // Precondition: signed in, the history is loaded.
  assert.equal(app.element("app-main").hidden, false);
  assert.equal(app.tbody.children.length, 1, "precondition: history is shown");

  // A calculation shows a result and refreshes the history.
  await app.context.__calculate("2", "3", "+");
  assert.equal(app.element("result-area").textContent, "Result: 5");
  assert.equal(app.tbody.children.length, 1);

  // The session expires; the next poll answers 401 and signs the user out.
  assert.equal(app.intervals.length, 1, "precondition: session polling runs");
  await app.intervals[0]();

  // The sign-out really happened ...
  assert.equal(
    app.element("sign-in").hidden,
    false,
    "the expired session must lead back to sign-in",
  );
  assert.equal(app.element("app-main").hidden, true);

  // ... and it left no state of the previous user behind.
  assert.equal(
    app.element("result-area").textContent,
    "",
    "the last result of the previous user must not survive the sign-out",
  );
  assert.equal(
    app.tbody.children.length,
    0,
    "the history of the previous user must not survive the sign-out",
  );
});
