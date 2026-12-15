-- Frontend calculation DB role with enforced timeout write scope.
--
-- TASK-34.7.3.3. H2 2.5.252 has table-level rights only: there is no
-- grantable EXECUTE right and no column-level grant, and an alias runs with
-- the caller's rights. The enforceable boundary is therefore a restricted
-- grant plus the precompiled trigger classes in h2-triggers.jar
-- (services/db). The H2 runtime image is a JRE, so the triggers cannot be
-- compiled from inline source; register the classes with
-- CALL 'fully.qualified.ClassName'.
--
-- __FRONTEND_DB_PASSWORD__ is replaced at provisioning time from the
-- unversioned secret source. No secret value is stored here (I7).
-- The password must not contain a single quote.
--
-- Requires the extended schema of TASK-34.7.7.1. Run as the H2 admin.

CREATE USER IF NOT EXISTS FRONTEND_CALC PASSWORD '__FRONTEND_DB_PASSWORD__';
ALTER USER FRONTEND_CALC SET PASSWORD '__FRONTEND_DB_PASSWORD__';

-- Read for history and result polling; write only the timeout row.
-- No DELETE right (revoked for idempotence if an earlier run granted it).
GRANT SELECT, INSERT, UPDATE ON calculation TO FRONTEND_CALC;
REVOKE DELETE ON calculation FROM FRONTEND_CALC;

-- Insert is restricted to the timeout row shape.
DROP TRIGGER IF EXISTS FRONTEND_CALC_TIMEOUT_INS;
CREATE TRIGGER FRONTEND_CALC_TIMEOUT_INS BEFORE INSERT ON calculation FOR EACH ROW
  CALL 'io.github.mcchaos.distributedcalculator.db.trigger.FrontendTimeoutInsertTrigger';

-- Supersede is restricted to a done/error row becoming timeout, changing
-- only status, result, error_code and resolved_at.
DROP TRIGGER IF EXISTS FRONTEND_CALC_TIMEOUT_UPD;
CREATE TRIGGER FRONTEND_CALC_TIMEOUT_UPD BEFORE UPDATE ON calculation FOR EACH ROW
  CALL 'io.github.mcchaos.distributedcalculator.db.trigger.FrontendTimeoutUpdateTrigger';

-- Defence in depth: the role has no DELETE grant either.
DROP TRIGGER IF EXISTS FRONTEND_CALC_NO_DEL;
CREATE TRIGGER FRONTEND_CALC_NO_DEL BEFORE DELETE ON calculation FOR EACH ROW
  CALL 'io.github.mcchaos.distributedcalculator.db.trigger.FrontendNoDeleteTrigger';
