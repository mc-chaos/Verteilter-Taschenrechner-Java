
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

const resultArea = document.getElementById("result-area");

async function calculate(a, b, operator) {
  resultArea.textContent = "";
  const res = await fetch("/api/calculate", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ a, b, operator }),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    resultArea.textContent = t("error") + ": " + (err.message || res.status);
    await loadHist();
    return;
  }
  const { correlationId } = await res.json();
  if (window.sendCalculateSpan) window.sendCalculateSpan(correlationId);
  const start = Date.now();
  let done = false;
  while (!done && Date.now() - start < 5000) {
    await new Promise(r => setTimeout(r, 500));
    const r = await fetch("/api/results/" + encodeURIComponent(correlationId));
    if (r.status === 404) { done = true; resultArea.textContent = t("error"); break; }
    const data = await r.json();
    if (r.status === 200) {
      done = true;
      if (data.status === "done") resultArea.textContent = t("result") + ": " + data.result;
      else if (data.status === "error") resultArea.textContent = t("error") + ": " + (data.error && data.error.message ? data.error.message : "");
      else if (data.status === "timeout") resultArea.textContent = t("timeout");
    }
  }
  if (!done) resultArea.textContent = t("timeout");
  await loadHist();
}

async function loadHist() {
  const r = await fetch("/api/history");
  if (!r.ok) return;
  const rows = await r.json();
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

applyLang();
loadHist();
