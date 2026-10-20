-- G2.5: the people and companies goods are received from. Suppliers are deactivated, never deleted.
CREATE TABLE IF NOT EXISTS suppliers (
    id                BIGSERIAL    PRIMARY KEY,
    name_ar           VARCHAR(150) NOT NULL,
    name_en           VARCHAR(150),
    company_name      VARCHAR(150),
    mobile            VARCHAR(20),
    -- storage key of the supplier's photo (a random name in file storage), null when there is none
    profile_image_key VARCHAR(255),
    is_active         BOOLEAN      NOT NULL DEFAULT TRUE,
    -- the built-in "New external supplier", used until the real supplier is saved
    is_placeholder    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_suppliers_mobile      ON suppliers (mobile) WHERE mobile IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_suppliers_placeholder ON suppliers (is_placeholder) WHERE is_placeholder;
CREATE INDEX IF NOT EXISTS idx_suppliers_name_ar ON suppliers (name_ar);

INSERT INTO suppliers (name_ar, name_en, is_placeholder)
SELECT 'مورد خارجي جديد', 'New external supplier', TRUE
WHERE NOT EXISTS (SELECT 1 FROM suppliers WHERE is_placeholder);
