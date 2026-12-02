-- =============================================================================
-- MIGRATION: Mevcut expense_db veritabanına performans indekslerini ekler.
-- Mevcut tablo ve verilere dokunmaz; tekrar çalıştırılması güvenlidir (idempotent).
-- Çalıştırma: psql -d expense_db -f migration_add_indexes.sql
-- =============================================================================

SET search_path TO expense_management;

-- Mevcut 3 çekirdek expense indeksi (yoksa oluşturulur)
CREATE INDEX IF NOT EXISTS ix_expense_status_dept_date
    ON expense (status, department_id, date, expense_id);

CREATE INDEX IF NOT EXISTS ix_expense_status_date
    ON expense (status, date, expense_id);

CREATE INDEX IF NOT EXISTS ix_expense_employee_date
    ON expense (employee_id, date, expense_id);

-- 1. Toplu ödeme listeleri (payout_batch <-> expense_approval JOIN) için FK indeksi
CREATE INDEX IF NOT EXISTS ix_approval_batch_id
    ON expense_approval (batch_id);

-- 2. Ödeme adayı harcamalar (v_eligible_payout_expense: batch_id IS NULL) için kısmi indeks
CREATE INDEX IF NOT EXISTS ix_approval_unbatched
    ON expense_approval (expense_id)
    WHERE batch_id IS NULL;

-- 3. Yönetici onay performansı ve denetim raporları için bileşik indeks
CREATE INDEX IF NOT EXISTS ix_approval_reviewer_date
    ON expense_approval (reviewed_by, reviewed_at);

-- 4. Kategori bazlı harcama analitiği için Covering Index (Index-Only Scan)
CREATE INDEX IF NOT EXISTS ix_expense_category_status_date
    ON expense (category_id, status, date)
    INCLUDE (price, currency_id);

-- 5. Satıcı bazlı harcama analitiği için Covering Index (Index-Only Scan)
CREATE INDEX IF NOT EXISTS ix_expense_vendor_date
    ON expense (vendor_id, date)
    INCLUDE (price, currency_id, status);

-- 6. Departman bazlı çalışan listesi ve JOIN'leri için bileşik indeks
CREATE INDEX IF NOT EXISTS ix_employee_department
    ON employee (department_id, employee_id);

-- İndeks oluşturulduktan sonra PostgreSQL sorgu planlayıcısının istatistiklerini güncelle
ANALYZE expense_management.department;
ANALYZE expense_management.employee;
ANALYZE expense_management.expense;
ANALYZE expense_management.expense_approval;
ANALYZE expense_management.payout_batch;