-- GL: a category has an Arabic name (required from now on) and an English name (optional).
-- Existing rows keep their name as the English name and get the Arabic one when next edited;
-- every category keeps at least one of the two.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = current_schema() AND table_name = 'categories' AND column_name = 'name') THEN
        ALTER TABLE categories RENAME COLUMN name TO name_en;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'categories_name_key') THEN
        ALTER TABLE categories RENAME CONSTRAINT categories_name_key TO categories_name_en_key;
    END IF;
END $$;

ALTER TABLE categories ALTER COLUMN name_en DROP NOT NULL;
ALTER TABLE categories ADD COLUMN IF NOT EXISTS name_ar VARCHAR(100);
ALTER INDEX IF EXISTS idx_categories_name RENAME TO idx_categories_name_en;

-- Unique per language; any number of categories may have no English name (NULLs never collide).
CREATE UNIQUE INDEX IF NOT EXISTS uq_categories_name_ar ON categories (name_ar);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_categories_has_name') THEN
        ALTER TABLE categories
            ADD CONSTRAINT chk_categories_has_name CHECK (name_ar IS NOT NULL OR name_en IS NOT NULL);
    END IF;
END $$;
