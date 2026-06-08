CREATE TABLE IF NOT EXISTS products (
    id                  BIGSERIAL      PRIMARY KEY,
    sku                 VARCHAR(50)    NOT NULL UNIQUE,
    barcode             VARCHAR(100)   UNIQUE,
    name                VARCHAR(200)   NOT NULL,
    description         TEXT,
    selling_price       NUMERIC(10, 2) NOT NULL,
    cost_price          NUMERIC(10, 2) NOT NULL,
    stock_quantity      INTEGER        NOT NULL DEFAULT 0,
    minimum_stock_level INTEGER        NOT NULL DEFAULT 0,
    unit_of_measure     VARCHAR(50)    NOT NULL,
    category_id         BIGINT         NOT NULL REFERENCES categories (id),
    is_active           BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_products_category_id ON products (category_id);
CREATE INDEX IF NOT EXISTS idx_products_sku        ON products (sku);
CREATE INDEX IF NOT EXISTS idx_products_barcode    ON products (barcode);
