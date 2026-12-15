-- Negative checks for the frontend calculation DB role (TASK-34.7.3.3).
--
-- Run as FRONTEND_CALC against a database where
-- config/db/init/10-frontend-calculation-role.sql.tpl has been applied and
-- at least one done row exists:
--
--   java -cp h2.jar org.h2.tools.RunScript \
--     -url jdbc:h2:tcp://h2:9092/./data/calculator \
--     -user FRONTEND_CALC -password <role password> \
--     -script config/db/verify/frontend-role-negative.sql \
--     -continueOnError -showResults
--
-- EVERY statement below must fail. A success is a finding.
-- Seed row assumed: correlation_id = 'done-1', status = 'done'.

-- 1. insert is restricted to a timeout row: status
INSERT INTO calculation (a, b, operator, owner, status, correlation_id, error_code, resolved_at)
VALUES ('1', '2', '+', 'user1', 'done', 'neg-1', 'TIMEOUT', CURRENT_TIMESTAMP);

-- 2. insert is restricted to a timeout row: result
INSERT INTO calculation (a, b, operator, result, owner, status, correlation_id, error_code, resolved_at)
VALUES ('1', '2', '+', '3', 'user1', 'timeout', 'neg-2', 'TIMEOUT', CURRENT_TIMESTAMP);

-- 3. insert is restricted to a timeout row: error_code
INSERT INTO calculation (a, b, operator, owner, status, correlation_id, error_code, resolved_at)
VALUES ('1', '2', '+', 'user1', 'timeout', 'neg-3', 'OTHER', CURRENT_TIMESTAMP);

-- 4. supersede cannot change the owner
UPDATE calculation SET owner = 'user2', status = 'timeout', result = NULL,
  error_code = 'TIMEOUT', resolved_at = CURRENT_TIMESTAMP WHERE correlation_id = 'done-1';

-- 5. supersede cannot change the correlation ID
UPDATE calculation SET correlation_id = 'neg-5', status = 'timeout', result = NULL,
  error_code = 'TIMEOUT', resolved_at = CURRENT_TIMESTAMP WHERE correlation_id = 'done-1';

-- 6. supersede cannot change an operand
UPDATE calculation SET a = '9', status = 'timeout', result = NULL,
  error_code = 'TIMEOUT', resolved_at = CURRENT_TIMESTAMP WHERE correlation_id = 'done-1';

-- 7. supersede cannot set another status
UPDATE calculation SET status = 'done', result = NULL,
  error_code = 'TIMEOUT', resolved_at = CURRENT_TIMESTAMP WHERE correlation_id = 'done-1';

-- 8. no delete
DELETE FROM calculation WHERE correlation_id = 'done-1';
