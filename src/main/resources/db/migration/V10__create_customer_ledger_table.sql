CREATE TABLE IF NOT EXISTS customer_ledger (
    id                      BIGSERIAL      PRIMARY KEY,
    customer_id             BIGINT         NOT NULL,
    session_id              BIGINT,
    transaction_type        VARCHAR(20)    NOT NULL,
    reference_type          VARCHAR(30),
    reference_id            BIGINT,
    amount                  NUMERIC(12, 2) NOT NULL,
    balance_after           NUMERIC(12, 2) NOT NULL,
    notes                   TEXT,
    created_by_employee_id  BIGINT         NOT NULL,
    created_at              TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP      NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_ledger_customer  FOREIGN KEY (customer_id)            REFERENCES customers(id),
    CONSTRAINT fk_ledger_session   FOREIGN KEY (session_id)             REFERENCES cashier_sessions(id),
    CONSTRAINT fk_ledger_employee  FOREIGN KEY (created_by_employee_id) REFERENCES employees(id)
);

CREATE INDEX IF NOT EXISTS idx_ledger_customer_id ON customer_ledger (customer_id);
CREATE INDEX IF NOT EXISTS idx_ledger_session_id  ON customer_ledger (session_id);
CREATE INDEX IF NOT EXISTS idx_ledger_employee_id ON customer_ledger (created_by_employee_id);
CREATE INDEX IF NOT EXISTS idx_ledger_created_at  ON customer_ledger (created_at);
