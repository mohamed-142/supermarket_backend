-- G2.5: goods arrive as deliveries. Each delivered line is a RECEIVE stock movement linked to its delivery.
CREATE TABLE IF NOT EXISTS deliveries (
    id                       BIGSERIAL     PRIMARY KEY,
    -- DLV-YYYYMMDD-NNNN, counting up within the day
    delivery_number          VARCHAR(20)   NOT NULL,
    supplier_id              BIGINT        NOT NULL,
    -- who really delivered, when recorded under "New external supplier"
    supplier_note            VARCHAR(255),
    invoice_number           VARCHAR(100),
    total_cost               NUMERIC(12, 2) NOT NULL,
    status                   VARCHAR(20)   NOT NULL DEFAULT 'RECEIVED',
    cancel_reason            TEXT,
    cancelled_at             TIMESTAMP,
    cancelled_by_employee_id BIGINT,
    created_by_employee_id   BIGINT        NOT NULL,
    created_at               TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMP     NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_deliveries_number UNIQUE (delivery_number),
    CONSTRAINT fk_deliveries_supplier     FOREIGN KEY (supplier_id)              REFERENCES suppliers (id),
    CONSTRAINT fk_deliveries_created_by   FOREIGN KEY (created_by_employee_id)   REFERENCES employees (id),
    CONSTRAINT fk_deliveries_cancelled_by FOREIGN KEY (cancelled_by_employee_id) REFERENCES employees (id),
    CONSTRAINT chk_deliveries_status CHECK (status IN ('RECEIVED', 'CANCELLED')),
    CONSTRAINT chk_deliveries_total_non_negative CHECK (total_cost >= 0),
    CONSTRAINT chk_deliveries_cancellation CHECK (
        (status = 'CANCELLED') = (cancelled_at IS NOT NULL AND cancel_reason IS NOT NULL))
);

CREATE INDEX IF NOT EXISTS idx_deliveries_supplier_id     ON deliveries (supplier_id);
CREATE INDEX IF NOT EXISTS idx_deliveries_created_by      ON deliveries (created_by_employee_id);
CREATE INDEX IF NOT EXISTS idx_deliveries_cancelled_by    ON deliveries (cancelled_by_employee_id);
CREATE INDEX IF NOT EXISTS idx_deliveries_created_at      ON deliveries (created_at);

-- Photos of the supplier's invoice; the files are in file storage under storage_key
CREATE TABLE IF NOT EXISTS delivery_photos (
    id           BIGSERIAL    PRIMARY KEY,
    delivery_id  BIGINT       NOT NULL,
    storage_key  VARCHAR(255) NOT NULL,
    content_type VARCHAR(50)  NOT NULL,
    size_bytes   BIGINT       NOT NULL,
    created_at   TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMP    NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_delivery_photos_delivery FOREIGN KEY (delivery_id) REFERENCES deliveries (id)
);

CREATE INDEX IF NOT EXISTS idx_delivery_photos_delivery_id ON delivery_photos (delivery_id);

ALTER TABLE stock_movements ADD COLUMN IF NOT EXISTS delivery_id BIGINT;
ALTER TABLE stock_movements DROP CONSTRAINT IF EXISTS fk_stock_movements_delivery;
ALTER TABLE stock_movements
    ADD CONSTRAINT fk_stock_movements_delivery FOREIGN KEY (delivery_id) REFERENCES deliveries (id);
CREATE INDEX IF NOT EXISTS idx_stock_movements_delivery_id ON stock_movements (delivery_id);

-- Cancelling a delivery takes its lines back out of stock
ALTER TABLE stock_movements DROP CONSTRAINT IF EXISTS chk_stock_movements_type;
ALTER TABLE stock_movements ADD CONSTRAINT chk_stock_movements_type CHECK (movement_type IN (
    'OPENING_BALANCE', 'RECEIVE', 'DELIVERY_CANCELLED', 'SALE', 'RETURN',
    'ADJUSTMENT_IN', 'ADJUSTMENT_OUT', 'DAMAGE', 'EXPIRED'));
