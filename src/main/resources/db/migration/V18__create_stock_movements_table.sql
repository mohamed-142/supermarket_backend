-- G2: every change to a product's stock is a movement: who, how much, why, and the stock afterwards.
-- quantity is always positive; the type gives the direction.
CREATE TABLE IF NOT EXISTS stock_movements (
    id                      BIGSERIAL      PRIMARY KEY,
    product_id              BIGINT         NOT NULL,
    movement_type           VARCHAR(20)    NOT NULL,
    quantity                NUMERIC(12, 3) NOT NULL,
    stock_after             NUMERIC(12, 3) NOT NULL,
    unit_cost               NUMERIC(10, 2),
    supplier_name           VARCHAR(150),
    supplier_invoice_number VARCHAR(100),
    reference_type          VARCHAR(30),
    reference_id            BIGINT,
    reason                  TEXT,
    -- null only for movements the system records on its own (opening balances)
    created_by_employee_id  BIGINT,
    created_at              TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP      NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_stock_movements_product  FOREIGN KEY (product_id)             REFERENCES products (id),
    CONSTRAINT fk_stock_movements_employee FOREIGN KEY (created_by_employee_id) REFERENCES employees (id),
    CONSTRAINT chk_stock_movements_quantity_positive    CHECK (quantity > 0),
    CONSTRAINT chk_stock_movements_stock_after_non_negative CHECK (stock_after >= 0),
    CONSTRAINT chk_stock_movements_type CHECK (movement_type IN (
        'OPENING_BALANCE', 'RECEIVE', 'SALE', 'RETURN',
        'ADJUSTMENT_IN', 'ADJUSTMENT_OUT', 'DAMAGE', 'EXPIRED'))
);

CREATE INDEX IF NOT EXISTS idx_stock_movements_product_id  ON stock_movements (product_id);
CREATE INDEX IF NOT EXISTS idx_stock_movements_employee_id ON stock_movements (created_by_employee_id);
CREATE INDEX IF NOT EXISTS idx_stock_movements_created_at  ON stock_movements (created_at);
CREATE INDEX IF NOT EXISTS idx_stock_movements_reference   ON stock_movements (reference_type, reference_id);

-- Stock on hand before history started, so every product's stock is explained by its movements.
INSERT INTO stock_movements (product_id, movement_type, quantity, stock_after)
SELECT p.id, 'OPENING_BALANCE', p.stock_quantity, p.stock_quantity
FROM products p
WHERE p.stock_quantity > 0
  AND NOT EXISTS (SELECT 1 FROM stock_movements m WHERE m.product_id = p.id);
