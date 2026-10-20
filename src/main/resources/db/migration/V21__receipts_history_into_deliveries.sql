-- G2.5: stock history from before deliveries existed, kept and fitted to the new model.

-- 1. A new product's starting stock was recorded as a receipt (G2); it is an opening balance: nobody
--    delivered it. Those are the product's first movement, from zero, with no cost or supplier details,
--    made when the product was created.
UPDATE stock_movements m
SET movement_type = 'OPENING_BALANCE'
FROM products p
WHERE p.id = m.product_id
  AND m.movement_type = 'RECEIVE'
  AND m.delivery_id IS NULL
  AND m.stock_after = m.quantity
  AND m.unit_cost IS NULL
  AND m.supplier_name IS NULL
  AND m.supplier_invoice_number IS NULL
  AND m.created_at <= p.created_at + INTERVAL '1 minute'
  AND NOT EXISTS (SELECT 1 FROM stock_movements earlier
                  WHERE earlier.product_id = m.product_id
                    AND (earlier.created_at, earlier.id) < (m.created_at, m.id));

-- 2. Every other receipt becomes a delivery of its own under "New external supplier" (the supplier was
--    free text), numbered by its day. The typed supplier name becomes the delivery's note and the invoice
--    number moves to the delivery. A receipt entered without a unit cost takes the product's cost price,
--    which receiving left unchanged in that case.
WITH receipts AS (
    SELECT m.id                                           AS movement_id,
           m.quantity,
           COALESCE(m.unit_cost, p.cost_price)            AS unit_cost,
           NULLIF(btrim(m.supplier_name), '')             AS supplier_note,
           NULLIF(btrim(m.supplier_invoice_number), '')   AS invoice_number,
           m.created_by_employee_id,
           m.created_at,
           'DLV-' || to_char(m.created_at, 'YYYYMMDD') || '-'
               || lpad((row_number() OVER (PARTITION BY m.created_at::date ORDER BY m.created_at, m.id))::text,
                       4, '0')                            AS delivery_number
    FROM stock_movements m
    JOIN products p ON p.id = m.product_id
    WHERE m.movement_type = 'RECEIVE'
      AND m.delivery_id IS NULL
),
created AS (
    INSERT INTO deliveries (delivery_number, supplier_id, supplier_note, invoice_number, total_cost,
                            created_by_employee_id, created_at, updated_at)
    SELECT r.delivery_number,
           (SELECT s.id FROM suppliers s WHERE s.is_placeholder),
           r.supplier_note,
           r.invoice_number,
           round(r.quantity * r.unit_cost, 2),
           r.created_by_employee_id,
           r.created_at,
           r.created_at
    FROM receipts r
    RETURNING id, delivery_number
)
UPDATE stock_movements m
SET delivery_id = c.id,
    unit_cost   = r.unit_cost
FROM receipts r
JOIN created c ON c.delivery_number = r.delivery_number
WHERE m.id = r.movement_id;

-- 3. From now on every receipt has a cost and belongs to a delivery, and the supplier lives on the delivery.
ALTER TABLE stock_movements DROP CONSTRAINT IF EXISTS chk_stock_movements_receipt_in_delivery;
ALTER TABLE stock_movements ADD CONSTRAINT chk_stock_movements_receipt_in_delivery
    CHECK (movement_type NOT IN ('RECEIVE', 'DELIVERY_CANCELLED') OR delivery_id IS NOT NULL);
ALTER TABLE stock_movements DROP CONSTRAINT IF EXISTS chk_stock_movements_receipt_cost;
ALTER TABLE stock_movements ADD CONSTRAINT chk_stock_movements_receipt_cost
    CHECK (movement_type <> 'RECEIVE' OR unit_cost IS NOT NULL);

ALTER TABLE stock_movements DROP COLUMN IF EXISTS supplier_name;
ALTER TABLE stock_movements DROP COLUMN IF EXISTS supplier_invoice_number;
