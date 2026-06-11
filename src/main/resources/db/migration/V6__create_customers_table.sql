CREATE TABLE IF NOT EXISTS customers (
    id                BIGSERIAL      PRIMARY KEY,
    customer_code     VARCHAR(50)    NOT NULL UNIQUE,
    full_name         VARCHAR(100)   NOT NULL,
    phone             VARCHAR(20)    NOT NULL UNIQUE,
    email             VARCHAR(150),
    password_hash     VARCHAR(255),
    account_balance   NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    credit_limit      NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    is_credit_enabled BOOLEAN        NOT NULL DEFAULT false,
    is_app_enabled    BOOLEAN        NOT NULL DEFAULT false,
    is_active         BOOLEAN        NOT NULL DEFAULT true,
    created_at        TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_customers_customer_code ON customers (customer_code);
CREATE INDEX IF NOT EXISTS idx_customers_phone         ON customers (phone);
CREATE INDEX IF NOT EXISTS idx_customers_email         ON customers (email);
CREATE INDEX IF NOT EXISTS idx_customers_is_active     ON customers (is_active);
