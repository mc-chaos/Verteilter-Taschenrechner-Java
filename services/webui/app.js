
const dict = {
  en: {
    title: "Distributed Calculator",
    calculate: "Calculate",
    operandA: "Operand A",
    operator: "Operator",
    operandB: "Operand B",
    calculateBtn: "Calculate",
    result: "Result",
    error: "Error",
    timeout: "calculation not answered",
    history: "History (last 10)",
    signIn: "Sign in",
    signOut: "Sign out",
    signedInAs: "Signed in as",
  },
  de: {
    title: "Verteilter Taschenrechner",
    calculate: "Berechnen",
    operandA: "Operand A",
    operator: "Operator",
    operandB: "Operand B",
    calculateBtn: "Berechnen",
    result: "Ergebnis",
    error: "Fehler",
    timeout: "Berechnung nicht beantwortet",
    history: "Verlauf (letzte 10)",
    signIn: "Anmelden",
    signOut: "Abmelden",
    signedInAs: "Angemeldet als",
  },
};

let lang = localStorage.getItem("lang") || "en";
function t(key) { return (dict[lang] && dict[lang][key]) || key; }

function applyLang() {
  document.querySelectorAll("[data-i18n]").forEach(el => {
    el.textContent = t(el.getAttribute("data-i18n"));
  });
  document.documentElement.lang = lang;
  document.getElementById("lang-en").setAttribute("aria-pressed", lang === "en");
  document.getElementById("lang-de").setAttribute("aria-pressed", lang === "de");
}

function setLang(l) { lang = l; localStorage.setItem("lang", l); applyLang(); }

document.getElementById("lang-en").addEventListener("click", () => setLang("en"));
document.getElementById("lang-de").addEventListener("click", () => setLang("de"));

// --- BFF session, sign-in and sign-out -------------------------------------
//
// The access and refresh tokens live only in the HttpOnly session cookie set
// by the BFF. The page sees nothing but the session status, so no token is
// ever written to localStorage or sessionStorage.

const SESSION_POLL_MS = 30000;

const signInLink = document.getElementById("sign-in");
const logoutForm = document.getElementById("logout-form");
const sessionUser = document.getElementById("session-user");
const appMain = document.getElementById("app-main");

let signedIn = false;
let csrf = null;
let sessionPollTimer = null;
// Bumped on every sign-out. In-flight responses capture the value they started
// with and are dropped once it changed, so a late answer cannot refill the
// result area or the history table of the previous session.
let epoch = 0;
// Counts started calculations. The first round keeps the page's trace ID;
// every further round rotates it first (see rotateTraceId in otel.js).
let calcRound = 0;

// Attaches the trace context of the current round to every API request, so
// nginx, frontend, backend/operator, DB, MQ, reply and WebUI of one
// calculation are exported under one trace ID.
function apiFetch(url, options = {}) {
  const headers = { ...(options.headers || {}) };
  const traceparent = window.currentTraceparent ? window.currentTraceparent() : null;
  if (traceparent) headers.traceparent = traceparent;
  return fetch(url, { ...options, headers });
}

function stopSessionPolling() {
  if (sessionPollTimer !== null) {
    clearInterval(sessionPollTimer);
    sessionPollTimer = null;
  }
}

function startSessionPolling() {
  stopSessionPolling();
  const myEpoch = epoch;
  sessionPollTimer = setInterval(async () => {
    try {
      const r = await apiFetch("/api/session");
      // A poll answer of the previous session must not sign out the next one.
      if (myEpoch !== epoch) return;
      if (r.status === 401) showSignedOut();
    } catch (e) { /* transient; keep polling */ }
  }, SESSION_POLL_MS);
}

function resetInMemoryTokens() {
  if (typeof window.resetOtlpToken === "function") window.resetOtlpToken();
  csrf = null;
}

function showSignedOut() {
  stopSessionPolling();
  resetInMemoryTokens();
  signedIn = false;
  // Invalidate every response that is still in flight from this session.
  epoch += 1;
  signInLink.hidden = false;
  logoutForm.hidden = true;
  sessionUser.hidden = true;
  sessionUser.textContent = "";
  appMain.hidden = true;
  // Drop the previous user's visible state as well: the form, the result area
  // and the history table must not survive the sign-out.
  ["a", "b", "operator", "csrf-param"].forEach(id => {
    const el = document.getElementById(id);
    if (el) el.value = "";
  });
  const resultAreaEl = document.getElementById("result-area");
  if (resultAreaEl) resultAreaEl.textContent = "";
  const historyBody = document.querySelector("#history-table tbody");
  if (historyBody) historyBody.innerHTML = "";
}

async function loadCsrf() {
  const myEpoch = epoch;
  try {
    const r = await apiFetch("/api/csrf");
    if (!r.ok) return null;
    const data = await r.json();
    // A late answer of the previous session must neither restore its token nor
    // survive a sign-out that happened while the request was in flight.
    if (myEpoch !== epoch) return null;
    // The sign-out itself still needs the token for its form, but it must not
    // keep it in memory: only a signed-in session may store it.
    if (signedIn) csrf = data;
    return data;
  } catch (e) {
    return null;
  }
}

async function showSignedIn(session) {
  const myEpoch = epoch;
  signedIn = true;
  signInLink.hidden = true;
  logoutForm.hidden = false;
  sessionUser.hidden = false;
  sessionUser.textContent = t("signedInAs") + " " + (session.subject || "");
  appMain.hidden = false;
  await loadCsrf();
  // A sign-out during the CSRF load must not be followed by a restarted poll
  // or a history load of the old session.
  if (!signedIn || myEpoch !== epoch) return;
  startSessionPolling();
  await loadHist();
}

async function refreshSession() {
  let r;
  try {
    r = await apiFetch("/api/session", { headers: { "Accept": "application/json" } });
  } catch (e) {
    showSignedOut();
    return;
  }
  if (r.status === 401) {
    showSignedOut();
    return;
  }
  if (!r.ok) return;
  const session = await r.json();
  if (!signedIn) await showSignedIn(session);
}

logoutForm.addEventListener("submit", async e => {
  e.preventDefault();
  // Stop polling and drop the in-memory OTLP token before leaving the page.
  stopSessionPolling();
  resetInMemoryTokens();
  signedIn = false;
  // Invalidate in-flight answers even if the navigation away from the page
  // never happens.
  epoch += 1;
  const c = csrf || await loadCsrf();
  if (!c) {
    showSignedOut();
    return;
  }
  const param = document.getElementById("csrf-param");
  param.name = c.parameterName;
  param.value = c.token;
  logoutForm.submit();
});

const resultArea = document.getElementById("result-area");

async function calculate(a, b, operator) {
  resultArea.textContent = "";
  // A new calculation starts a new trace: rotate the global trace ID before
  // the first request of this round so the old ID is not reused.
  if (calcRound > 0 && window.rotateTraceId) window.rotateTraceId();
  calcRound += 1;
  const myEpoch = epoch;
  const c = csrf || await loadCsrf();
  if (myEpoch !== epoch) return;
  if (!c) {
    showSignedOut();
    return;
  }
  const res = await apiFetch("/api/calculate", {
    method: "POST",
    headers: { "Content-Type": "application/json", [c.headerName]: c.token },
    body: JSON.stringify({ a, b, operator }),
  });
  if (myEpoch !== epoch) return;
  if (res.status === 401) {
    showSignedOut();
    return;
  }
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    if (myEpoch !== epoch) return;
    resultArea.textContent = t("error") + ": " + (err.message || res.status);
    await loadHist();
    return;
  }
  const { correlationId } = await res.json();
  if (myEpoch !== epoch) return;
  if (window.sendCalculateSpan) window.sendCalculateSpan(correlationId);
  const start = Date.now();
  let done = false;
  while (!done && Date.now() - start < 5000) {
    await new Promise(r => setTimeout(r, 500));
    const r = await apiFetch("/api/results/" + encodeURIComponent(correlationId));
    if (myEpoch !== epoch) return;
    if (r.status === 401) {
      // The session expired: stop polling and lead back to sign-in instead
      // of reporting a timeout or an error.
      showSignedOut();
      return;
    }
    if (r.status === 404) { done = true; resultArea.textContent = t("error"); break; }
    const data = await r.json();
    if (myEpoch !== epoch) return;
    if (r.status === 200) {
      done = true;
      if (data.status === "done") resultArea.textContent = t("result") + ": " + data.result;
      else if (data.status === "error") resultArea.textContent = t("error") + ": " + (data.error && data.error.message ? data.error.message : "");
      else if (data.status === "timeout") resultArea.textContent = t("timeout");
    }
  }
  if (myEpoch !== epoch) return;
  if (!done) resultArea.textContent = t("timeout");
  await loadHist();
}

async function loadHist() {
  const myEpoch = epoch;
  const r = await apiFetch("/api/history");
  if (myEpoch !== epoch) return;
  if (r.status === 401) {
    // The session expired while refreshing the history: lead back to sign-in.
    showSignedOut();
    return;
  }
  if (!r.ok) return;
  const rows = await r.json();
  if (myEpoch !== epoch) return;
  const tbody = document.querySelector("#history-table tbody");
  if (!tbody) return;
  tbody.innerHTML = "";
  rows.forEach(row => {
    const tr = document.createElement("tr");
    [row.id, row.a, row.operator, row.b, row.result].forEach(v => {
      const td = document.createElement("td");
      td.textContent = v;
      tr.appendChild(td);
    });
    tbody.appendChild(tr);
  });
}

document.getElementById("calc-form").addEventListener("submit", e => {
  e.preventDefault();
  const a = document.getElementById("a").value;
  const b = document.getElementById("b").value;
  const operator = document.getElementById("operator").value;
  calculate(a, b, operator);
});

// --- Client address behind the own edge proxy ------------------------------
//
// X-Forwarded-For is set by the client as well and must never be believed on
// its own. Only a request that comes from one of our own proxies may carry a
// trustworthy header; every other peer is reported with its real address.
function clientAddress({ remoteAddress, forwardedFor, trustedProxies }) {
  const fromTrustedProxy = Array.isArray(trustedProxies) && trustedProxies.includes(remoteAddress);
  if (!fromTrustedProxy || !forwardedFor) return remoteAddress;
  // The header grows from left to right: each proxy appends the address it
  // saw. The left entries are the ones a client can forge, the rightmost is
  // the one the nearest proxy (our own) set, so only the last entry counts.
  const entries = forwardedFor.split(",");
  const last = entries[entries.length - 1].trim();
  return last || remoteAddress;
}

applyLang();
refreshSession();
