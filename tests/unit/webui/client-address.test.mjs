// Tests for services/webui/app.js: the client address is taken from the
// X-Forwarded-For header only when the request comes from the own proxy.
//
// The project has no JavaScript unit-test framework (no package.json, no
// jest/vitest). This test therefore uses only Node's built-in test runner and
// assertion module and installs nothing:
//
//   node --test tests/unit/webui/client-address.test.mjs
//
// app.js is a plain browser script, so it runs in a vm context with a minimal
// DOM double. The pure function clientAddress is exposed on globalThis for the
// assertions, the same way result-polling.test.mjs exposes calculate.
import { test } from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import vm from "node:vm";

const appSource = fs.readFileSync(
  new URL("../../../services/webui/app.js", import.meta.url),
  "utf8",
);

// The own edge proxy as the deployment configures it (nginx in front of the
// WebUI). A test value, not a real address of the environment.
const PROXY = "10.0.0.2";
const CLIENT = "203.0.113.7";
const PEER = "198.51.100.9";

function makeElement(id) {
  return {
    id,
    hidden: false,
    textContent: "",
    value: "",
    attributes: {},
    addEventListener() {},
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

function jsonResponse(status, body) {
  return {
    status,
    ok: status >= 200 && status < 300,
    json: async () => body,
  };
}

function boot() {
  const elements = new Map();
  const element = (id) => {
    if (!elements.has(id)) elements.set(id, makeElement(id));
    return elements.get(id);
  };
  const document = {
    documentElement: {},
    getElementById: element,
    querySelectorAll: () => [],
    querySelector: () => null,
    createElement: (tag) => makeElement(tag),
  };
  const context = vm.createContext({
    console,
    document,
    window: {},
    localStorage: { getItem: () => null, setItem: () => {} },
    // The initial session refresh must settle; its answer is irrelevant here.
    fetch: async () => jsonResponse(200, {}),
    setTimeout: () => 0,
    setInterval: () => 0,
    clearInterval: () => {},
  });
  vm.runInContext(
    `${appSource}\n;globalThis.__clientAddress = clientAddress;`,
    context,
  );
  return context;
}

function clientAddress(context, input) {
  return context.__clientAddress(input);
}

test("a header from the trusted proxy yields the client address", () => {
  const context = boot();
  assert.equal(
    clientAddress(context, {
      remoteAddress: PROXY,
      forwardedFor: CLIENT,
      trustedProxies: [PROXY],
    }),
    CLIENT,
  );
});

test("a forged header from a direct peer is ignored", () => {
  const context = boot();
  assert.equal(
    clientAddress(context, {
      remoteAddress: PEER,
      forwardedFor: "1.2.3.4",
      trustedProxies: [PROXY],
    }),
    PEER,
    "only the own proxy may set the header; a direct peer must not be believed",
  );
});

test("a missing header falls back to the peer address even from the proxy", () => {
  const context = boot();
  assert.equal(
    clientAddress(context, {
      remoteAddress: PROXY,
      trustedProxies: [PROXY],
    }),
    PROXY,
  );
});

test("an empty header falls back to the peer address even from the proxy", () => {
  const context = boot();
  assert.equal(
    clientAddress(context, {
      remoteAddress: PROXY,
      forwardedFor: "",
      trustedProxies: [PROXY],
    }),
    PROXY,
  );
});

test("a header list yields its last entry", () => {
  // X-Forwarded-For grows left to right: each proxy appends the address it
  // saw. The leftmost entries are the ones a client can forge, the rightmost
  // is the one the nearest proxy (our own) set. Our proxy overwrites the
  // header with $remote_addr, but a list can still arrive and only the last
  // entry is trustworthy.
  const context = boot();
  assert.equal(
    clientAddress(context, {
      remoteAddress: PROXY,
      forwardedFor: `1.2.3.4, ${CLIENT}`,
      trustedProxies: [PROXY],
    }),
    CLIENT,
  );
});

test("without a trusted proxy the header is always ignored", () => {
  const context = boot();
  assert.equal(
    clientAddress(context, {
      remoteAddress: PEER,
      forwardedFor: CLIENT,
      trustedProxies: [],
    }),
    PEER,
  );
});
