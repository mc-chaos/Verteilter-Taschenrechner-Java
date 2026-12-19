// Minimal OTLP/HTTP JSON span sender. No external SDK, no CDN.
// Reads trace context from <meta name="traceparent"> injected by nginx.

function readTraceparent() {
  const m = document.querySelector('meta[name="traceparent"]');
  if (!m) return null;
  const parts = (m.getAttribute("content") || "").split("-");
  // 00-<traceid>-<parentid>-<flags>
  if (parts.length !== 4) return null;
  return { traceId: parts[1], parentId: parts[2], flags: parts[3] };
}

// The W3C traceparent of the current calculation round. nginx injects it into
// the page; every API request of the round carries it and the OTLP span uses
// it, so the whole round stays one trace.
function currentTraceparent() {
  const ctx = readTraceparent();
  if (!ctx) return null;
  return `00-${ctx.traceId}-${ctx.parentId}-${ctx.flags}`;
}

// A fresh 64-bit span id in the lowercase hex form W3C traceparent expects.
function newSpanId() {
  if (typeof crypto !== "undefined" && crypto.randomUUID) {
    return crypto.randomUUID().replace(/-/g, "").slice(0, 16);
  }
  return ("" + Math.random()).slice(2, 18);
}

// The span id minted by the last rotation: the WebUI is the root of that
// trace, so its calculate span reuses this id and has no parent.
let rotatedRootSpanId = null;

// Starts a new round: advances the global trace ID so the next calculation,
// its result and its history requests are not attributed to the previous
// trace. The 128-bit ID advances nibble by nibble, so it changes on every
// round and an old ID is never handed out again. The previous trace's span id
// is not a valid parent in the new trace, so a fresh root span id is minted.
function rotateTraceId() {
  const ctx = readTraceparent();
  if (!ctx) return null;
  const traceId = ctx.traceId.replace(/[0-9a-f]/gi, (c) =>
    ((parseInt(c, 16) + 1) & 0xf).toString(16));
  rotatedRootSpanId = newSpanId();
  const m = document.querySelector('meta[name="traceparent"]');
  if (m) m.setAttribute("content", `00-${traceId}-${rotatedRootSpanId}-${ctx.flags}`);
  return traceId;
}

function nowNs() { return (BigInt(Date.now()) * 1000000n).toString(); }

// --- In-memory OTLP token ---------------------------------------------------
//
// The OTLP token is short lived and is kept in a JavaScript variable only:
// never in localStorage, never in sessionStorage, never in a readable cookie.
// It is renewed silently at half-life through POST /api/otlp-token and once
// more on an OTLP 401. When no token can be minted (401, 429, 5xx, network)
// telemetry is dropped silently: the calculation continues and the user is
// not told.

const OTLP_TOKEN_ENDPOINT = "/api/otlp-token";
const OTLP_TOKEN_DEFAULT_LIFETIME_MS = 300000; // 300 s design value
const OTLP_RENEW_AT_FRACTION = 0.5;            // renew at half-life
const OTLP_MIN_MINT_INTERVAL_MS = 30000;       // mint bound: 1 token per 30 s

let otlpToken = null;
let otlpTokenExpiresAt = 0;
let otlpRenewTimer = null;
let otlpMintPromise = null;
let otlpLastMintAt = 0;
let otlpCsrf = null;

function clearOtlpToken() {
  otlpToken = null;
  otlpTokenExpiresAt = 0;
  if (otlpRenewTimer !== null) {
    clearTimeout(otlpRenewTimer);
    otlpRenewTimer = null;
  }
}

function scheduleOtlpRenewal(lifetimeMs) {
  if (otlpRenewTimer !== null) clearTimeout(otlpRenewTimer);
  const delay = Math.max(1000, Math.floor(lifetimeMs * OTLP_RENEW_AT_FRACTION));
  otlpRenewTimer = setTimeout(() => {
    otlpRenewTimer = null;
    otlpToken = null;
    mintOtlpToken().catch(() => {});
  }, delay);
}

async function fetchOtlpCsrf() {
  if (otlpCsrf) return otlpCsrf;
  try {
    const r = await fetch("/api/csrf");
    if (!r.ok) return null;
    otlpCsrf = await r.json();
    return otlpCsrf;
  } catch (e) {
    return null;
  }
}

function mintOtlpToken() {
  if (otlpMintPromise) return otlpMintPromise;
  if (otlpToken && Date.now() - otlpLastMintAt < OTLP_MIN_MINT_INTERVAL_MS) {
    return Promise.resolve(otlpToken);
  }
  otlpMintPromise = (async () => {
    try {
      const csrf = await fetchOtlpCsrf();
      if (!csrf) return null;
      otlpLastMintAt = Date.now();
      const res = await fetch(OTLP_TOKEN_ENDPOINT, {
        method: "POST",
        headers: { "Accept": "application/json", [csrf.headerName]: csrf.token },
      });
      if (res.status === 429 || !res.ok) {
        // Mint bound exceeded, session gone or server error: no telemetry.
        clearOtlpToken();
        return null;
      }
      const data = await res.json();
      const minted = data.token || data.access_token || data.otlpToken;
      if (!minted) {
        clearOtlpToken();
        return null;
      }
      const lifetime = Number(data.expires_in) > 0
        ? Number(data.expires_in) * 1000
        : OTLP_TOKEN_DEFAULT_LIFETIME_MS;
      otlpToken = minted;
      otlpTokenExpiresAt = Date.now() + lifetime;
      scheduleOtlpRenewal(lifetime);
      return otlpToken;
    } catch (e) {
      clearOtlpToken();
      return null;
    } finally {
      otlpMintPromise = null;
    }
  })();
  return otlpMintPromise;
}

async function currentOtlpToken() {
  if (otlpToken && Date.now() < otlpTokenExpiresAt) return otlpToken;
  return mintOtlpToken();
}

async function postSpan(body, token) {
  return fetch("/otlp/v1/traces", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      ...(token ? { "Authorization": "Bearer " + token } : {}),
    },
    body: JSON.stringify(body),
  });
}

async function sendSpan(body) {
  let token = await currentOtlpToken();
  if (!token) return; // silently no telemetry
  try {
    let res = await postSpan(body, token);
    if (res.status === 401) {
      // Token rejected: drop it, mint once more, retry once.
      clearOtlpToken();
      token = await mintOtlpToken();
      if (!token) return;
      res = await postSpan(body, token);
    }
    if (res.status === 401 || res.status === 429) clearOtlpToken();
  } catch (e) { /* telemetry never affects the calculation */ }
}

async function sendCalculateSpan(correlationId) {
  const ctx = readTraceparent();
  if (!ctx) return;
  // After a rotation the WebUI is the root of the trace: the span carries the
  // minted root id and has no parent from the previous trace.
  const isRotatedRoot = rotatedRootSpanId !== null && ctx.parentId === rotatedRootSpanId;
  const spanId = isRotatedRoot ? rotatedRootSpanId : newSpanId();
  const parentSpanId = isRotatedRoot ? "" : ctx.parentId;
  const attributes = [{ key: "operation", value: { stringValue: "calculate" } }];
  if (correlationId) {
    attributes.push({ key: "correlation.id", value: { stringValue: correlationId } });
  }
  const start = nowNs();
  // end after a tick; fire-and-forget
  setTimeout(async () => {
    const end = nowNs();
    const body = {
      resourceSpans: [{
        scopeSpans: [{
          spans: [{
            traceId: ctx.traceId,
            spanId: spanId,
            parentSpanId: parentSpanId,
            name: "calculate",
            kind: 3,
            startTimeUnixNano: start,
            endTimeUnixNano: end,
            attributes: attributes,
          }],
        }],
      }],
    };
    await sendSpan(body);
  }, 10);
}

// The correlation id is only known after the POST response, so app.js calls
// this once it has one; the span stays fire-and-forget.
window.sendCalculateSpan = sendCalculateSpan;
// app.js tags its API requests with the round's traceparent and rotates the
// trace ID when a new calculation starts.
window.currentTraceparent = currentTraceparent;
window.rotateTraceId = rotateTraceId;

// Called by app.js on logout or when the session is gone; drops the token and
// the pending renewal so no telemetry leaves the page afterwards.
window["resetOtlpToken"] = function resetOtlpToken() {
  clearOtlpToken();
  otlpCsrf = null;
};
