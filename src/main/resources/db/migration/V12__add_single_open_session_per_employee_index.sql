-- An employee may have at most one OPEN cashier session at a time.
-- Enforced in the database so concurrent "open session" requests cannot both succeed.
CREATE UNIQUE INDEX IF NOT EXISTS uq_cashier_sessions_employee_open
    ON cashier_sessions (employee_id)
    WHERE status = 'OPEN';
