-- =============================================================================
-- MIGRATION: expense sıcak-yol index'leri (zaten yüklü expense_db için)
-- -----------------------------------------------------------------------------
-- Yeni kurulumlar bu index'leri create_schema.sql'den alır. Bu dosya, SCHEMA'yı
-- yeniden kurmadan MEVCUT veritabanına aynı index'leri eklemek içindir.
-- Çalıştırma:  psql -d expense_db -f 2_28Kasim_add_expense_indexes.sql
-- Idempotent (IF NOT EXISTS) — tekrar çalıştırmak güvenlidir.
-- =============================================================================

SET search_path TO expense_management;

-- manager/admin onay kuyruğu: WHERE status=? AND department_id IN (...) ORDER BY date, expense_id
CREATE INDEX IF NOT EXISTS ix_expense_status_dept_date
    ON expense (status, department_id, date, expense_id);

-- finance_admin (tüm şirket) + onaylanmış tarihçe: WHERE status=? ORDER BY date, expense_id
CREATE INDEX IF NOT EXISTS ix_expense_status_date
    ON expense (status, date, expense_id);

-- "Taleplerim": WHERE employee_id=? ORDER BY date DESC, expense_id DESC
CREATE INDEX IF NOT EXISTS ix_expense_employee_date
    ON expense (employee_id, date, expense_id);
