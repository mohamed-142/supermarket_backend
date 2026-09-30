-- Goods sold by weight or volume need fractional quantities (e.g. 0.750 kg).
-- Three decimals = gram / millilitre precision. INTEGER -> NUMERIC is lossless and keeps
-- the existing chk_products_stock_quantity_non_negative constraint (V11).
ALTER TABLE products
    ALTER COLUMN stock_quantity      TYPE NUMERIC(12, 3),
    ALTER COLUMN minimum_stock_level TYPE NUMERIC(12, 3);

ALTER TABLE sale_items
    ALTER COLUMN quantity TYPE NUMERIC(12, 3);
