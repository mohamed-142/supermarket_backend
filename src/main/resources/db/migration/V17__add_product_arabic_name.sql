-- GL: a product has an Arabic name (required from now on) and an English name (optional).
-- Existing rows keep their name as the English name and get the Arabic one when next edited;
-- every product keeps at least one of the two.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = current_schema() AND table_name = 'products' AND column_name = 'name') THEN
        ALTER TABLE products RENAME COLUMN name TO name_en;
    END IF;
END $$;

ALTER TABLE products ALTER COLUMN name_en DROP NOT NULL;
ALTER TABLE products ADD COLUMN IF NOT EXISTS name_ar VARCHAR(200);
ALTER INDEX IF EXISTS idx_products_name RENAME TO idx_products_name_en;
CREATE INDEX IF NOT EXISTS idx_products_name_ar ON products (name_ar);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_products_has_name') THEN
        ALTER TABLE products
            ADD CONSTRAINT chk_products_has_name CHECK (name_ar IS NOT NULL OR name_en IS NOT NULL);
    END IF;
END $$;
