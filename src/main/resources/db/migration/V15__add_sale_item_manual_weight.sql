-- Flags sale lines whose weight the cashier typed instead of scanning a scale label, for audit.
ALTER TABLE sale_items
    ADD COLUMN IF NOT EXISTS manual_weight BOOLEAN NOT NULL DEFAULT FALSE;
