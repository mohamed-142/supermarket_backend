CREATE TABLE IF NOT EXISTS cashier_sessions (
    id            BIGSERIAL      PRIMARY KEY,
    employee_id   BIGINT         NOT NULL REFERENCES employees (id),
    opened_at     TIMESTAMP      NOT NULL,
    closed_at     TIMESTAMP,
    opening_cash  NUMERIC(10, 2) NOT NULL,
    closing_cash  NUMERIC(10, 2),
    status        VARCHAR(10)    NOT NULL,
    created_at    TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_cashier_sessions_employee_id ON cashier_sessions (employee_id);
CREATE INDEX IF NOT EXISTS idx_cashier_sessions_status      ON cashier_sessions (status);
