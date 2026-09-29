-- Sale amounts must be non-negative and a discount can never exceed the subtotal.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_sales_amounts_valid') THEN
        ALTER TABLE sales
            ADD CONSTRAINT chk_sales_amounts_valid
            CHECK (subtotal >= 0 AND discount >= 0 AND discount <= subtotal AND total >= 0);
    END IF;
END $$;
