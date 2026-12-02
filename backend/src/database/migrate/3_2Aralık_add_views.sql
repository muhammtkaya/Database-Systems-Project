-- =============================================================================
-- MIGRATION: Mevcut expense_db veritabanına 5 VIEW ekler.
-- Mevcut tablo ve verilere dokunmaz; tekrar çalıştırılması güvenlidir (idempotent).
-- Çalıştırma: psql -d expense_db -f migration_add_views.sql
-- =============================================================================

SET search_path TO expense_management;

-- 1. v_expense_detail: 6 tablolu harcama detay JOIN'ini tekilleştirir
CREATE OR REPLACE VIEW expense_management.v_expense_detail AS
SELECT
    e.expense_id,
    e.employee_id,
    emp.first_name,
    emp.last_name,
    emp.first_name || ' ' || emp.last_name AS employee_name,
    e.department_id,
    d.name  AS department_name,
    e.vendor_id,
    v.name  AS vendor_name,
    e.category_id,
    c.name  AS category_name,
    e.currency_id,
    cur.name AS currency_name,
    e.date,
    e.price,
    e.status,
    a.reviewed_by,
    a.reviewed_at,
    a.batch_id,
    a.note  AS decision_note
FROM expense_management.expense e
JOIN expense_management.employee   emp ON emp.employee_id   = e.employee_id
JOIN expense_management.department d   ON d.department_id   = e.department_id
JOIN expense_management.vendor     v   ON v.vendor_id       = e.vendor_id
JOIN expense_management.category   c   ON c.category_id     = e.category_id
JOIN expense_management.currency   cur ON cur.currency_id   = e.currency_id
LEFT JOIN expense_management.expense_approval a ON a.expense_id = e.expense_id;

-- 2. v_employee_directory: password_hash kolonunu gizler, departman + rol adını tek sorguda verir
CREATE OR REPLACE VIEW expense_management.v_employee_directory AS
SELECT
    e.employee_id,
    e.first_name,
    e.last_name,
    e.department_id,
    d.name AS department_name,
    e.super_id,
    e.role_id,
    r.name AS role_name,
    (e.role_id >= 2) AS is_manager,
    e.start_date,
    e.mail
FROM expense_management.employee e
LEFT JOIN expense_management.department d ON d.department_id = e.department_id
JOIN expense_management.role            r ON r.role_id       = e.role_id;

-- 3. v_department_hierarchy: özyinelemeli departman alt-ağacını tekilleştirir (UNION ile döngü korumalı)
CREATE OR REPLACE VIEW expense_management.v_department_hierarchy AS
WITH RECURSIVE dept_tree AS (
    SELECT
        department_id AS root_department_id,
        department_id AS descendant_department_id,
        0             AS depth
    FROM expense_management.department
    UNION
    SELECT
        dt.root_department_id,
        d.department_id AS descendant_department_id,
        dt.depth + 1    AS depth
    FROM expense_management.department d
    JOIN dept_tree dt ON d.super_department_id = dt.descendant_department_id
)
SELECT root_department_id, descendant_department_id, depth
FROM dept_tree;

-- 4. v_eligible_payout_expense: onaylanmış ve henüz toplu ödemeye bağlanmamış harcamalar
CREATE OR REPLACE VIEW expense_management.v_eligible_payout_expense AS
SELECT *
FROM expense_management.v_expense_detail
WHERE status = 'APPROVED' AND batch_id IS NULL;

-- 5. v_payout_batch_summary: toplu ödeme listelerini kalem sayısıyla özetler
CREATE OR REPLACE VIEW expense_management.v_payout_batch_summary AS
SELECT
    b.batch_id,
    b.description,
    b.payment_date,
    b.status,
    COUNT(a.expense_id) AS item_count
FROM expense_management.payout_batch b
LEFT JOIN expense_management.expense_approval a ON a.batch_id = b.batch_id
GROUP BY b.batch_id, b.description, b.payment_date, b.status;