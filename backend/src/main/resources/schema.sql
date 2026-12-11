CREATE TABLE IF NOT EXISTS calculation (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    a          VARCHAR(255) NOT NULL,
    b          VARCHAR(255) NOT NULL,
    operator   VARCHAR(8)   NOT NULL,
    result     VARCHAR(255) NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_calculation_id_desc ON calculation (id DESC);
