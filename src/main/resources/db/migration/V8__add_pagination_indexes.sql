-- Indexes supporting pagination sort and search on high-growth tables

-- Products: name search and sort, active filter
CREATE INDEX IF NOT EXISTS idx_products_name        ON products (name);
CREATE INDEX IF NOT EXISTS idx_products_is_active   ON products (is_active);

-- Categories: name search (small but used in dropdowns)
CREATE INDEX IF NOT EXISTS idx_categories_name      ON categories (name);

-- Customers: full_name search and sort
CREATE INDEX IF NOT EXISTS idx_customers_full_name  ON customers (full_name);

-- Sales: created_at sort (most common ordering for history views)
CREATE INDEX IF NOT EXISTS idx_sales_created_at     ON sales (created_at);

-- Cashier sessions: opened_at sort
CREATE INDEX IF NOT EXISTS idx_cashier_sessions_opened_at ON cashier_sessions (opened_at);

-- Employees: full_name sort
CREATE INDEX IF NOT EXISTS idx_employees_full_name  ON employees (full_name);
