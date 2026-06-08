CREATE TABLE IF NOT EXISTS sales (
    id             BIGSERIAL      PRIMARY KEY,
    receipt_number VARCHAR(50)    NOT NULL UNIQUE,
    employee_id    BIGINT         NOT NULL REFERENCES employees (id),
    session_id     BIGINT         NOT NULL REFERENCES cashier_sessions (id),
    subtotal       NUMERIC(10, 2) NOT NULL,
    discount       NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    tax            NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    total          NUMERIC(10, 2) NOT NULL,
    payment_method VARCHAR(20)    NOT NULL,
    created_at     TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_sales_employee_id    ON sales (employee_id);
CREATE INDEX IF NOT EXISTS idx_sales_session_id     ON sales (session_id);
CREATE INDEX IF NOT EXISTS idx_sales_receipt_number ON sales (receipt_number);

CREATE TABLE IF NOT EXISTS sale_items (
    id          BIGSERIAL      PRIMARY KEY,
    sale_id     BIGINT         NOT NULL REFERENCES sales (id),
    product_id  BIGINT         NOT NULL REFERENCES products (id),
    quantity    INTEGER        NOT NULL,
    unit_price  NUMERIC(10, 2) NOT NULL,
    total_price NUMERIC(10, 2) NOT NULL,
    created_at  TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_sale_items_sale_id    ON sale_items (sale_id);
CREATE INDEX IF NOT EXISTS idx_sale_items_product_id ON sale_items (product_id);
