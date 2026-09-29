-- Safety net against overselling: stock can never go below zero,
-- even if two concurrent sales slip past the application-level check.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_products_stock_quantity_non_negative') THEN
        ALTER TABLE products
            ADD CONSTRAINT chk_products_stock_quantity_non_negative CHECK (stock_quantity >= 0);
    END IF;
END $$;
