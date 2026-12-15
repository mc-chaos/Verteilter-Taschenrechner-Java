-- Cleanup DB role with read, lock and delete rights for retention.
--
-- TASK-68. The cleanup job runs under its own identity instead of
-- FRONTEND_CALC: the frontend role has no DELETE grant and its BEFORE
-- DELETE trigger rejects a frontend delete, so retention could never remove
-- a row.
--
-- __CLEANUP_DB_PASSWORD__ is replaced at provisioning time from the
-- unversioned secret source. No secret value is stored here (I7).
-- The password must not contain a single quote.
--
-- Requires the extended schema of TASK-34.7.7.1. Run as the H2 admin.

CREATE USER IF NOT EXISTS CLEANUP_CALC PASSWORD '__CLEANUP_DB_PASSWORD__';
ALTER USER CLEANUP_CALC SET PASSWORD '__CLEANUP_DB_PASSWORD__';

-- Retention reads the table, locks rows with SELECT ... FOR UPDATE and
-- deletes the excess rows. No INSERT: the job never creates history.
GRANT SELECT, UPDATE, DELETE ON calculation TO CLEANUP_CALC;

-- The FRONTEND_CALC triggers only act for that session, so they do not
-- block the cleanup deletes.
