---
id: TASK-95
title: Harden the server side of the SOAP endpoint
status: Done
assignee: []
created_date: '2026-12-16 01:19'
updated_date: '2026-12-17 18:09'
labels:
  - security
  - soap
  - m4
dependencies: []
type: task
ordinal: 210000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F1 of TASK-71: WebServiceConfig defines no SaajSoapMessageFactory bean, so the backend uses the default factory with a 10 MB limit and no guard tests. Add the same explicit message factory (bounded size) and XXE/size guard tests as on the client side.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-17 17:56
---
Judge-Gate TASK-95: PASS (keine Auflagen)

Geprueft gegen HEAD 44c0b5e (git diff origin/main..HEAD: nur WebServiceConfig.java +22 und WebServiceConfigMessageFactoryTest.java +119). Der Task hat keine formalen AC, daher Pruefung gegen die Task-Beschreibung (Review F1 von TASK-71: explizite Factory-Bean mit begrenzter Groesse und XXE-/Groessen-Guard-Tests wie auf der Clientseite).

- Explizite, groessenbegrenzte Bean: WebServiceConfig.java:35-41 - @Bean messageFactory() (Beanname = Methodenname, vom MessageDispatcherServlet unter dem Well-known-Name erwartet), setMaxMessageSize(DataSize.ofMegabytes(1)) in Zeile 38, afterPropertiesSet() in Zeile 39. Gleiches Muster wie Client SoapClientConfig.java:56-57 (1 MB, afterPropertiesSet).
- SOAP-Version: Keine setSoapVersion-Erzwingung in der Prod-Factory, also Default SOAP 1.1 - der Testlauf loggt "Creating SAAJ 1.3 MessageFactory with SOAP 1.1 Protocol". Passt zur WSDL calculator.wsdl:3,44 (Namespace wsdl/soap/ und Transport soap/http = SOAP 1.1). Der Kontrolltest (Testzeilen 72-80) akzeptiert einen SOAP-1.1-Envelope (Namespace in Testzeile 95).
- Echte Prod-Factory, nicht vakuum: Testzeilen 113-117 holen die Bean per AnnotationConfigApplicationContext(WebServiceConfig.class).getBean(SaajSoapMessageFactory.class) - keine im Test handgebaute Factory. Groessen-Guard Testzeilen 40-52: 1,5-MB-Nachricht erzeugt SoapMessageCreationException mit "Maximum message size exceeded" (bei 10-MB-Default waere der Test rot). XXE-Guard Testzeilen 55-70: DOCTYPE mit SYSTEM-Entity auf Canary-Datei wird mit SoapMessageCreationException abgelehnt, Canary-String kommt in keiner Ursache der Fehlerkette vor. Kontrollfall Testzeilen 72-80: kleine SOAP-1.1-Nachricht wird akzeptiert.
- Rot-vor-Gruen: ffbd6b9 enthaelt nur die Testdatei (git show --stat ffbd6b9), die Testdatei ist identisch zu HEAD (git diff ffbd6b9..HEAD fuer die Testdatei ist leer), die Parent-Konfig von ffbd6b9 enthaelt kein Saaj/messageFactory (git show ffbd6b9^:...WebServiceConfig.java | grep -n Saaj ohne Treffer), einziger Delta-Commit 44c0b5e fuegt nur die Bean hinzu. Ohne die Bean hat getBean(Class) (Testzeile 116) null Kandidaten und wirft NoSuchBeanDefinitionException; der aktuelle Gruenlauf zeigt zugleich genau eine Factory-Bean im Kontext (sonst NoUniqueBeanDefinitionException). Ein separater Rerun in einem Temp-Worktree war vom Host blockiert (Permission denied bei git worktree add), der Rot-Nachweis ist daher ueber den Commit-Diff belegt.
- Lauf: ./mvnw -o -pl backend test -Dtest=WebServiceConfigMessageFactoryTest,CalculationEndpointTest -> Tests run: 10, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS.
- Sonstiges: Keine neuen TODOs in den geaenderten Dateien (grep ohne Treffer), keine offenen Auflagen aus frueheren Gates (Task-Datei ohne Kommentare vor diesem Votum). Dokumentation/CHANGELOG ist Aufgabe des nachfolgenden Documentation-Gates und keine Auflage dieses Gates. Keine Dateien durch den Judge geaendert.
---

author: orchestrator
created: 2026-12-17 18:09
---
Judge: PASS. Review: PASS (F1/F2 fixed, frontend twin filed). Test gate: PASS (3/3 guards, 7/7 existing ws tests, no SOAP version forced). Docs: CHANGELOG security entry d30ba0f. Merged via PR https://github.com/mc-chaos/Verteilter-Taschenrechner-Java/pull/75, commit 254fb4b8e9a2773dfba1fe2209f9c490c6a1a3d5.
---
<!-- COMMENTS:END -->
