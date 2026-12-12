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

function nowNs() { return (BigInt(Date.now()) * 1000000n).toString(); }

async function sendCalculateSpan(correlationId) {
  const ctx = readTraceparent();
  if (!ctx) return;
  const spanId = (crypto && crypto.randomUUID) ? crypto.randomUUID().replace(/-/g, "").slice(0, 16) : ("" + Math.random()).slice(2, 18);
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
            parentSpanId: ctx.parentId,
            name: "calculate",
            kind: 3,
            startTimeUnixNano: start,
            endTimeUnixNano: end,
            attributes: attributes,
          }],
        }],
      }],
    };
    try {
      await fetch("/otlp/v1/traces", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body),
      });
    } catch (e) { /* ignore */ }
  }, 10);
}

// The correlation id is only known after the POST response, so app.js calls
// this once it has one; the span stays fire-and-forget.
window.sendCalculateSpan = sendCalculateSpan;
