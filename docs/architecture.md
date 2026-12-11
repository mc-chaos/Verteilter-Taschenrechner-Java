# Architektur — {{projektname}}

[README](../README.md) → [docs/index.md](index.md) → **architecture.md**

> Grundgerüst für die Architekturdokumentation. Alle Platzhalter im Format
> `{{name}}` sind zu ersetzen.

## 1. Überblick

{{kurze-architekturbeschreibung}}

## 2. Kontext und Ziele

- **Fachlicher Kontext:** `{{fachlicher-kontext}}`
- **Technische Ziele:** `{{technische-ziele}}`
- **Qualitätsmerkmale:** `{{qualitaetsmerkmale}}`

## 3. Systemkontext (C4 Level 1)

| Akteur/System | Beschreibung | Beziehung |
|---------------|--------------|-----------|
| `{{akteur-oder-system}}` | `{{beschreibung}}` | `{{beziehung}}` |

```text
{{systemkontext-diagramm}}
```

## 4. Container/Komponenten (C4 Level 2/3)

| Container/Komponente | Verantwortung | Technologie |
|----------------------|---------------|-------------|
| `{{komponente}}` | `{{verantwortung}}` | `{{technologie}}` |

## 5. Datenmodell

- **Entitäten:** `{{entitaeten}}`
- **Beziehungen:** `{{beziehungen}}`
- **Persistenz:** `{{datenhaltung}}`

## 6. Schnittstellen

| Schnittstelle | Typ | Beschreibung |
|---------------|-----|--------------|
| `{{schnittstelle}}` | `{{typ}}` | `{{beschreibung}}` |

## 7. Deployment und Betrieb

- **Umgebungen:** `{{umgebungen}}`
- **Deployment:** `{{deployment}}`
- **Observability:** siehe [Observability-Konzept](observability.md); hier
  Signale, Exportweg, Backend und Verantwortliche eintragen.

## 8. Querschnittsthemen

- **Sicherheit:** `{{sicherheit}}`
- **Fehlerbehandlung:** `{{fehlerbehandlung}}`
- **Konfiguration:** `{{konfiguration}}`

## 9. Architekturentscheidungen

Wichtige Entscheidungen werden als ADR dokumentiert:
[docs/adr/README.md](adr/README.md)

## 10. Offene Fragen

- [ ] `{{frage}}`

## 11. Referenzen

- [docs/index.md](index.md) — Dokumentations-Index
- [docs/PROJECT.md](PROJECT.md) — Projektübersicht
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
