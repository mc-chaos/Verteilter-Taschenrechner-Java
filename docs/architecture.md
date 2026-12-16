# Architecture — Distributed Calculator

[README](../README.md) → [docs/index.md](index.md) → **architecture.md**

> Scaffold for the architecture documentation. All placeholders in the format
> `{{name}}` are to be replaced.

## 1. Overview

{{short-architecture-description}}

## 2. Context and goals

- **Business context:** `{{business-context}}`
- **Technical goals:** `{{technical-goals}}`
- **Quality attributes:** `{{quality-attributes}}`

## 3. System context (C4 Level 1)

| Actor/System | Description | Relationship |
|--------------|-------------|--------------|
| `{{actor-or-system}}` | `{{description}}` | `{{relationship}}` |

```text
{{system-context-diagram}}
```

## 4. Containers/components (C4 Level 2/3)

| Container/Component | Responsibility | Technology |
|---------------------|----------------|------------|
| `{{component}}` | `{{responsibility}}` | `{{technology}}` |

## 5. Data model

- **Entities:** `{{entities}}`
- **Relationships:** `{{relationships}}`
- **Persistence:** `{{data-storage}}`

## 6. Interfaces

| Interface | Type | Description |
|-----------|------|-------------|
| `{{interface}}` | `{{type}}` | `{{description}}` |

## 7. Deployment and operation

- **Environments:** `{{environments}}`
- **Deployment:** `{{deployment}}`
- **Observability:** see [Observability concept](observability.md); enter
  signals, export path, backend and responsible parties here.

## 8. Cross-cutting concerns

- **Security:** `{{security}}`
- **Error handling:** `{{error-handling}}`
- **Configuration:** `{{configuration}}`

## M3 microservices view

In M3 the backend becomes a router. The frontend contract (SOAP over
Artemis) stays unchanged; the backend dispatches each calculation to a
stateless per-operator microservice over an internal HTTP/JSON hop.

```text
frontend (SOAP) -> backend (router) --HTTP/JSON, 1 s timeout--> operator-add/sub/mul/div
backend -> H2
```

- Router: `Calculator` interface with `LocalCalculator` (default) and
  `RemoteCalculator` (selected by `CALCULATOR_DISPATCH=remote`).
- Operator services: one image, one operator per instance, selected by
  `CALCULATOR_OPERATOR`; allow-listed operators only; stateless.
- Internal hop: `POST /calculate` with JSON `{a,b,operator}`, 1 s connect
  and read timeout (worst case 2 s), below the 4 s JMS reply budget.
  Transport failures, 5xx and unparseable bodies become
  `SERVICE_UNAVAILABLE`; business codes are preserved.
- Operator URLs are allow-listed; no user input is interpolated into
  routing.

## 9. Architecture decisions

Important decisions are documented as ADRs:
[docs/adr/README.md](adr/README.md)

## 10. Open questions

- [ ] `{{question}}`

## 11. References

- [docs/index.md](index.md) — documentation index
- [docs/PROJECT.md](PROJECT.md) — project overview
- [docs/adr/README.md](adr/README.md) — Architecture Decision Records

## jlink spike

- Module set: java.base java.compiler java.datatransfer java.xml java.prefs
  java.desktop java.instrument java.logging java.management
  java.security.sasl java.naming java.net.http java.scripting
  java.security.jgss java.transaction.xa java.sql jdk.crypto.ec jdk.jfr
  jdk.localedata jdk.unsupported
- Runtime size: 73 MB (target/runtime); image size 93 MB
- Build script: scripts/build-jlink-runtime.sh (reproducible)
- Host libs copied into image: /lib64 (glibc + X11/AWT libs from ldd
  closure)
- Crypto-policies copied from host: /etc/crypto-policies (required by
  java.security include)
- Container /health JSON: `{"status":"ok","javaVersion":"25.0.4",
  "timeZone":"Europe/Berlin","locale":"de-DE","tmpWritable":true,
  "httpsStatus":200,"user":"email-mcp"}`
- User: real UID 1001:1001 (name from host passwd, not meaningful on scratch)
- Locale: de-DE proven with -Duser.language=de -Duser.country=DE; default en-US
- tmpfs: image requires a writable /tmp tmpfs mount (--tmpfs /tmp),
  otherwise startup fails
- Criteria:

  | Criterion | Result |
  |---|---|
  | status ok | PASS |
  | httpsStatus 200 | PASS |
  | timeZone Europe/Berlin | PASS |
  | tmpWritable true | PASS |
  | user UID 1001 | PASS |
  | locale de-DE (default en-US) | PASS |

- Rounds: 3 (round1: missing dynamic libs; round2: missing crypto-policies;
  round3: TZ/user.name via env, passed)
