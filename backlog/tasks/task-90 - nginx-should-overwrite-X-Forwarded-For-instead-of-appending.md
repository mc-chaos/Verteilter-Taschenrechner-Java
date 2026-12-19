---
id: TASK-90
title: nginx should overwrite X-Forwarded-For instead of appending
status: Done
assignee: []
created_date: '2026-12-15 21:58'
updated_date: '2026-12-17 16:44'
labels:
  - security
  - config
  - m4
dependencies: []
type: task
ordinal: 205000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review R1 of TASK-73: services/webui/idp-proxy.conf uses $proxy_add_x_forwarded_for, so a client-sent XFF chain is appended. If Rauthy picks the leftmost entry, the client IP is spoofable regardless of the trusted range. nginx is the only proxy: proxy_set_header X-Forwarded-For $remote_addr is the robust variant. Verify how Rauthy selects the client IP first.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-17 16:33
---
Judge-Votum TASK-90: PASS
Geprüft gegen HEAD 1531713 über origin/main (b4270ea roter Test/prover + 1531713 Fix/smith; git diff origin/main..HEAD = nur services/webui/idp-proxy.conf + tests/unit/nginx-idp-xff.bats). Nur gelesen und bats gelaufen, keine Datei durch mich geändert.

Aufgabenlage: Keine expliziten Acceptance Criteria (backlog task view TASK-90: "No acceptance criteria defined") - geprüft gegen die Beschreibung (Review R1 von TASK-73).

1) (a) Rauthy-Client-IP / Begründung: STICHHALTIG
- config/idp/rauthy.cfg:22 proxy_mode = true; :23-28 trusted_proxies bewusst nicht in der cfg, einzige Quelle TRUSTED_PROXIES, einziger Proxy ist nginx im webui-Container.
- podman-compose.yml:624-630 TRUSTED_PROXIES=10.89.0.0/16 mit Begründung "nginx ... is the only TLS entry point and the only expected proxy on calc-net, and it sets X-Forwarded-For".
- Die exakte Parse-Reihenfolge (leftmost o.ae.) ist im Repo nicht belegt - für diesen Fix nicht entscheidungsrelevant: Mit genau einem Wert ($remote_addr, von nginx gesetzt) liefert jede denkbare Auswahl (erste/letzte/nicht-vertrauenswürdige Stelle) dieselbe Adresse. client-gesendete Kette erreicht Rauthy gar nicht mehr.

2) (b) Fix: ERFUELLT
- services/webui/idp-proxy.conf:13-15 neu: Kommentar + proxy_set_header X-Forwarded-For $remote_addr; X-Real-IP $remote_addr unverändert. Auf origin/main stand dort $proxy_add_x_forwarded_for (git show origin/main:services/webui/idp-proxy.conf:13).

3) Test nicht vakuum: BELEGT
- tests/unit/nginx-idp-xff.bats:53-55 sed kopiert die proxy_set_header-Zeilen unverändert aus der echten Datei (nur proxy_pass umgebogen, proxy_ssl_* gestrichen); :68-70 mountet nginx.conf + Snippet ins Image; :75 sendet gefaelschten XFF/X-Real-IP 203.0.113.7; :88-103 assertet XFF == REAL ($remote_addr), kein Komma (Einzelwert), gefaelschte Adresse nirgends in der Ausgabe.
- Rot-Phase nachvollzogen ohne Dateiänderung: git diff b4270ea..HEAD -- tests/unit/nginx-idp-xff.bats ist leer (Test unverändert), bei b4270ea war in idp-proxy.conf noch $proxy_add_x_forwarded_for gesetzt (b4270ea:...:13) - XFF waere "203.0.113.7, <remote_addr>" gewesen und haette :93/:96/:100 verletzt. Der Test muss also vor dem Fix fehlschlagen.
- Eigener Lauf sequenziell im Worktree: bats tests/unit/nginx-idp-xff.bats -> "1..1 / ok 1 the IdP proxy replaces a forged X-Forwarded-For with the real client address", EXIT=0. Kein Skip (sonst "# skip" in der TAP-Ausgabe; Image vorhanden).

4) B1 Beobachtung frontend-proxy (KEINE Auflage, an Review-Lane):
- services/webui/frontend-proxy.conf:12-14 setzt X-Forwarded-Proto/Host/Port, aber kein X-Forwarded-For - ein client-gesendetes XFF wird an das Frontend durchgereicht. Kein belegter Vertrauens-Sink im Repo: grep nach getRemoteAddr/X-Forwarded-For in services/frontend 0 Treffer ausserhalb von nginx/idp; IP-Entscheidung am Edge ist XFF-immun (services/webui/nginx.conf:41 limit_req_zone $binary_remote_addr); das Frontend nutzt Forwarded-Header nur fuer Redirect-URLs (frontend/src/main/resources/application.yml:3-7, nginx.conf:80-85). Daher kein Mangel gegen diese Task-Beschreibung (Rauthy/idp-proxy). Latentes Risiko, falls das Frontend je remoteAddr vertraut - Review/Folge-Task kann $remote_addr dort angleichen oder das Durchreichen bewusst dokumentieren. Nicht blockierend fuer TASK-90.

5) Uebrige Pruefpunkte
- Fruehere Gates: TASK-73 Judge PASS und Review R1 als Ursprung von TASK-90 (TASK-73 Kommentar #1/#2); keine offenen Auflagen an TASK-90.
- Keine neuen TODO/FIXME im Diff (grep ueber git diff: keine Treffer).
- D1 Dokumentation: CHANGELOG-Eintrag zu TASK-90 liegt im Worktree uncommitted vor (git status " M CHANGELOG.md", CHANGELOG.md:274-278), nicht in HEAD - gehoert zum spaeteren Documentation-Gate der Kette (wie bei TASK-73 PASS vermerkt), keine Auflage an diesem Gate.

Urteil: PASS - Auflagen: keine. B1 ist ein benannter Hinweis an Review, kein Blocker.
---

author: orchestrator
created: 2026-12-17 16:44
---
Judge: PASS. Review: PASS (R1 Forwarded-header fixed, T2/T3 filed). Test gate: PASS (bats 2/2, nginx -t ok, all unit bats 12/12). Merged via PR https://github.com/mc-chaos/Verteilter-Taschenrechner-Java/pull/70, commit 5cf1edcd2f5936cc5dd3156a25c75e2726171ef1.
---
<!-- COMMENTS:END -->
