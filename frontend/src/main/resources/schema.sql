-- Embedded-database schema for the frontend read path.
--
-- Production uses the H2 database provisioned by the backend (schema owner)
-- and the restricted FRONTEND_CALC role; Spring Boot runs this file only for
-- an embedded datasource (the default `spring.sql.init.mode=embedded`), so it
-- keeps the module's own tests and local runs self-contained without
-- duplicating DDL in a test fixture. Keep it in sync with
-- backend/src/main/resources/schema.sql.
CREATE TABLE IF NOT EXISTS calculation (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    a              VARCHAR(255) NOT NULL,
    b              VARCHAR(255) NOT NULL,
    operator       VARCHAR(8)   NOT NULL,
    result         VARCHAR(255),
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    owner          VARCHAR(255) NOT NULL,
    status         VARCHAR(255) NOT NULL,
    correlation_id VARCHAR(255) NOT NULL,
    error_code     VARCHAR(255),
    resolved_at    TIMESTAMP    NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_calculation_id_desc ON calculation (id DESC);
