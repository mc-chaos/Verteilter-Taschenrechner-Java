# H2 calculation database image

The image runs the H2 TCP server for `calculation` and carries the
precompiled frontend triggers of TASK-34.7.3.3.

## Build stages (`Containerfile`)

1. `fetch` (`maven:3.9-eclipse-temurin-25`): resolves H2 2.5.252 into
   `/opt/h2/h2.jar`.
2. `triggers` (`maven:3.9-eclipse-temurin-25`): `mvn -q -B package` on this
   module produces `target/h2-triggers.jar`.
3. Runtime (`eclipse-temurin:25.0.5.1_2-jre`): copies both jars and starts
   H2 with `-cp /opt/h2/h2.jar:/opt/h2/h2-triggers.jar`.

The runtime stays a JRE. H2 cannot compile trigger source without `javac`,
so the classes are compiled in the JDK stage and loaded from the jar.

## Trigger classes

Package `io.github.mcchaos.distributedcalculator.db.trigger`:

- `FrontendTimeoutInsertTrigger` - insert is restricted to the timeout row
  shape (`status = timeout`, `result = null`, `error_code = TIMEOUT`,
  `resolved_at`, `owner` and `correlation_id` set).
- `FrontendTimeoutUpdateTrigger` - supersede only from `done`/`error` to
  `timeout`, changing only `status`, `result`, `error_code`, `resolved_at`;
  `id`, `a`, `b`, `operator`, `created_at`, `owner`, `correlation_id` are
  immutable.
- `FrontendNoDeleteTrigger` - defence in depth; the role has no `DELETE`
  grant.

All three act only for the `FRONTEND_CALC` session; the backend (`sa`) is
unaffected.

## Build

```bash
mvn -q -f services/db/pom.xml package   # -> services/db/target/h2-triggers.jar
podman-compose -f podman-compose.yml build h2
```

## Registration DDL

H2 2.5.252 creates class triggers with `CALL`; `AS` expects Java source.
The registration lives in
`config/db/init/10-frontend-calculation-role.sql.tpl`:

```sql
CREATE TRIGGER FRONTEND_CALC_TIMEOUT_INS BEFORE INSERT ON calculation FOR EACH ROW
  CALL 'io.github.mcchaos.distributedcalculator.db.trigger.FrontendTimeoutInsertTrigger';
CREATE TRIGGER FRONTEND_CALC_TIMEOUT_UPD BEFORE UPDATE ON calculation FOR EACH ROW
  CALL 'io.github.mcchaos.distributedcalculator.db.trigger.FrontendTimeoutUpdateTrigger';
CREATE TRIGGER FRONTEND_CALC_NO_DEL BEFORE DELETE ON calculation FOR EACH ROW
  CALL 'io.github.mcchaos.distributedcalculator.db.trigger.FrontendNoDeleteTrigger';
```

H2 loads a class trigger lazily on the first firing row, so the jar must be
on the **server** classpath, not only on the client's.
