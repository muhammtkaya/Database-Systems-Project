-- =============================================================================
-- KARMAŞIK (NON-TRIVIAL) ANALİTİK SORGULAR  —  Harcama Yönetim Sistemi
-- -----------------------------------------------------------------------------
-- BIL372 Son Rapor — proje tanımı "Not" paragrafı gereği:
--   En az 5 analitik sorgu; her biri 3+ tablo JOIN, alt sorgu (subquery) ve
--   GROUP BY/HAVING veya Pencere Fonksiyonu (Window Function) içerir.
--
-- Tutarlar kuruş (minor unit) olarak saklanır; /100.0 ile TL'ye çevrilir.
-- Tutarlar para birimleri arasında TOPLANMAZ: her sorgu currency kırılımı tutar.
-- Varsayılan durum süzgeci: APPROVED + PAID (gerçekleşmiş harcama).
--
-- Her sorgunun planını görmek için başındaki EXPLAIN satırını açın:
--   psql -d expense_db -f analytical_queries.sql
-- =============================================================================

SET search_path TO expense_management;

-- -----------------------------------------------------------------------------
-- SORGU 1 — Kategori bazında harcama payı (% within currency)
--   Teknik: 3 tablo JOIN + GROUP BY + Pencere Fonksiyonu SUM() OVER(PARTITION BY)
--   Uygulama karşılığı: Raporlar sayfası → "Kategori Bazında" kırılımı + pay %
-- -----------------------------------------------------------------------------
-- EXPLAIN (ANALYZE, BUFFERS)
SELECT
    c.name                                             AS category,
    cur.name                                           AS currency,
    SUM(e.price) / 100.0                               AS total,
    ROUND(100.0 * SUM(e.price)
          / SUM(SUM(e.price)) OVER (PARTITION BY e.currency_id), 2) AS pct_within_currency,
    COUNT(*)                                           AS expense_count
FROM expense e
JOIN category c   ON c.category_id = e.category_id
JOIN currency cur ON cur.currency_id = e.currency_id
WHERE e.status IN ('APPROVED', 'PAID')
GROUP BY c.category_id, c.name, e.currency_id, cur.name
ORDER BY cur.name, total DESC;

-- -----------------------------------------------------------------------------
-- SORGU 2 — Her para biriminde en çok harcama yapılan ilk 5 satıcı (vendor)
--   Teknik: JOIN + GROUP BY + Pencere Fonksiyonu RANK() OVER + dış ALT SORGU
--   Uygulama karşılığı: Raporlar sayfası → satıcı (vendor) filtresi / satıcı kırılımı
-- -----------------------------------------------------------------------------
-- EXPLAIN (ANALYZE, BUFFERS)
SELECT vendor, currency, total, expense_count, rnk
FROM (
    SELECT
        v.name                 AS vendor,
        cur.name               AS currency,
        e.currency_id          AS currency_id,
        SUM(e.price) / 100.0   AS total,
        COUNT(*)               AS expense_count,
        RANK() OVER (PARTITION BY e.currency_id ORDER BY SUM(e.price) DESC) AS rnk
    FROM expense e
    JOIN vendor v     ON v.vendor_id = e.vendor_id
    JOIN currency cur ON cur.currency_id = e.currency_id
    WHERE e.status IN ('APPROVED', 'PAID')
    GROUP BY v.vendor_id, v.name, e.currency_id, cur.name
) ranked
WHERE rnk <= 5
ORDER BY currency, rnk;

-- -----------------------------------------------------------------------------
-- SORGU 3 — Aylık harcama trendi ve bir önceki aya göre değişim
--   Teknik: ALT SORGU (aylık aggregate) + Pencere Fonksiyonu LAG() OVER
--   Uygulama karşılığı: Raporlar sayfası → "Dönem Bazında" (granularity=month) trend
-- -----------------------------------------------------------------------------
-- EXPLAIN (ANALYZE, BUFFERS)
SELECT
    bucket,
    currency,
    total,
    total - LAG(total) OVER (PARTITION BY currency ORDER BY bucket) AS change_vs_prev_month,
    ROUND(
        100.0 * (total - LAG(total) OVER (PARTITION BY currency ORDER BY bucket))
        / NULLIF(LAG(total) OVER (PARTITION BY currency ORDER BY bucket), 0), 1
    ) AS pct_change
FROM (
    SELECT
        DATE_TRUNC('month', e.date)::date AS bucket,
        cur.name                          AS currency,
        SUM(e.price) / 100.0              AS total
    FROM expense e
    JOIN currency cur ON cur.currency_id = e.currency_id
    WHERE e.status IN ('APPROVED', 'PAID')
    GROUP BY 1, cur.name
) monthly
ORDER BY currency, bucket;

-- -----------------------------------------------------------------------------
-- SORGU 4 — Ortalama departman harcamasının ÜZERİNDE harcayan departmanlar
--   Teknik: 3 tablo JOIN + GROUP BY + HAVING + (iç içe) ALT SORGU
--   Uygulama karşılığı: Üst yönetim panelinde "bütçe sapması" göstergesi
-- -----------------------------------------------------------------------------
-- EXPLAIN (ANALYZE, BUFFERS)
SELECT
    d.name               AS department,
    cur.name             AS currency,
    SUM(e.price) / 100.0 AS total,
    COUNT(*)             AS expense_count
FROM expense e
JOIN department d ON d.department_id = e.department_id
JOIN currency cur ON cur.currency_id = e.currency_id
WHERE e.status IN ('APPROVED', 'PAID')
GROUP BY d.department_id, d.name, e.currency_id, cur.name
HAVING SUM(e.price) > (
    SELECT AVG(dept_total)
    FROM (
        SELECT SUM(e2.price) AS dept_total
        FROM expense e2
        WHERE e2.status IN ('APPROVED', 'PAID')
        GROUP BY e2.department_id, e2.currency_id
    ) per_department
)
ORDER BY total DESC;

-- -----------------------------------------------------------------------------
-- SORGU 5 — Bir departman alt-ağacındaki (recursive) en çok harcayan ilk 10 çalışan
--   Teknik: 4 tablo JOIN + özyinelemeli VIEW üzerinden ALT SORGU + GROUP BY + LIMIT
--   Uygulama karşılığı: Departman yöneticisi raporu (REQ-08, recursive kapsam)
-- -----------------------------------------------------------------------------
-- EXPLAIN (ANALYZE, BUFFERS)
SELECT
    emp.first_name || ' ' || emp.last_name AS employee,
    d.name                                 AS department,
    cur.name                               AS currency,
    SUM(e.price) / 100.0                   AS total,
    COUNT(*)                               AS expense_count
FROM expense e
JOIN employee emp ON emp.employee_id = e.employee_id
JOIN department d ON d.department_id = e.department_id
JOIN currency cur ON cur.currency_id = e.currency_id
WHERE e.department_id IN (
        SELECT descendant_department_id
        FROM v_department_hierarchy
        WHERE root_department_id = 1
    )
  AND e.status IN ('APPROVED', 'PAID')
GROUP BY emp.employee_id, emp.first_name, emp.last_name, d.name, e.currency_id, cur.name
ORDER BY total DESC
LIMIT 10;
