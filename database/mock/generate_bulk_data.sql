-- =============================================================================
-- TAM SENTETİK VERİ ÜRETİMİ (REGENERATE)  —  Harcama Yönetim Sistemi
-- -----------------------------------------------------------------------------
-- Amaç:
--   * TÜM örnek/mock veriyi tek yerden üretmek.
--   * Referans verisi (category, vendor, currency) BOŞSA bu betik ekler
--     (role, create_schema.sql'de tanımlıdır). Önkoşul: yalnızca create_schema.sql.
--   * ESKİ organizasyon + işlem verilerini SİL, YENİDEN üret.
--   * Gerçekçi ölçek: 40 departman (hiyerarşik ağaç), 2000 çalışan,
--     ~350.000 harcama (çalışan başına ~175 — tek kişiye yığılmaz).
--
-- Yöntem: Tek geçişli, set-based INSERT ... SELECT (generate_series). Her satır
--   için random()'ın yeniden değerlendirilmesi LATERAL ile zorlanır.
--
-- Çalıştırma:
--   psql -d expense_db -f generate_bulk_data.sql
--   -- harcama satır sayısını değiştirmek için:
--   psql -d expense_db -v row_count=500000 -f generate_bulk_data.sql
--
-- NOT: İçerik TRUNCATE ile başladığı için idempotenttir; tekrar çalıştırmak
--      veriyi çoğaltmaz, sıfırdan üretir. Tek işlemde (BEGIN/COMMIT) çalışır;
--      hata olursa hiçbir değişiklik kalıcı olmaz.
-- =============================================================================

-- public: pgcrypto (crypt/gen_salt) fonksiyonları için
SET search_path TO expense_management, public;

-- Parametreler (dışarıdan -v ... ile ezilebilir)
\if :{?row_count}  \else \set row_count 350000 \endif
\if :{?dept_count} \else \set dept_count 40     \endif
\if :{?emp_count}  \else \set emp_count 2000     \endif

CREATE EXTENSION IF NOT EXISTS pgcrypto;  -- isimli hesaplar için gerçek BCrypt

BEGIN;

-- -----------------------------------------------------------------------------
-- 0a) Referans verisi (yoksa ekle) — role create_schema.sql'de tanımlıdır.
--     Bu tablolar TRUNCATE edilmez; yalnızca tamamen boşsa tohumlanır (idempotent).
-- -----------------------------------------------------------------------------
INSERT INTO category (name)
SELECT c FROM unnest(ARRAY[
    'Yiyecek & İçecek','Ulaşım','Konaklama','Yazılım & Lisans',
    'Donanım','Eğitim','Ofis Giderleri','Pazarlama']::text[]) AS c
WHERE NOT EXISTS (SELECT 1 FROM category);

INSERT INTO vendor (name)
SELECT v FROM unnest(ARRAY[
    'AWS Cloud Services','Türk Hava Yolları','Ofis Kırtasiye A.Ş.','Google Ads',
    'Microsoft Azure','Pegasus Hava Yolları','Hilton Otelleri','Meta Business',
    'LinkedIn Talent Solutions','Turkcell Kurumsal','Hepsiburada Kurumsal','Trendyol Kurumsal',
    'Yurtiçi Kargo','Aras Kargo','Shell Filo Yönetimi','Opet Kurumsal',
    'Sodexo Yemek Kartı','Multinet Up','Atlassian Software','Zoom Video Communications']::text[]) AS v
WHERE NOT EXISTS (SELECT 1 FROM vendor);

INSERT INTO currency (name, decimal_name)
SELECT n, d FROM (VALUES
    ('Türk Lirası','Kuruş'),('Amerikan Doları','Sent'),('Euro','Sent')) AS t(n, d)
WHERE NOT EXISTS (SELECT 1 FROM currency);

-- -----------------------------------------------------------------------------
-- 0b) Eski organizasyon + işlem verisini temizle (referans tabloları hariç)
-- -----------------------------------------------------------------------------
TRUNCATE expense_management.expense_approval,
         expense_management.expense,
         expense_management.payout_batch,
         expense_management.employee,
         expense_management.department
    RESTART IDENTITY CASCADE;

-- -----------------------------------------------------------------------------
-- 1) DEPARTMANLAR: :dept_count adet, 4'lü hiyerarşik ağaç
--    super_department_id her zaman daha küçük bir id'ye bakar (döngüsüz).
--    manager_id şimdilik NULL; çalışanlar eklendikten sonra atanır.
-- -----------------------------------------------------------------------------
WITH dn AS (
    SELECT ARRAY[
        'Genel Müdürlük','Bilgi Teknolojileri','Finans ve Muhasebe','Pazarlama',
        'İnsan Kaynakları','Satış ve İş Geliştirme','Operasyon ve Lojistik','Hukuk ve Uyum',
        'Yazılım Geliştirme','Veri Mühendisliği','Siber Güvenlik','Bulut Altyapı',
        'Kalite Güvence','Ürün Yönetimi','Bütçe ve Raporlama','Hazine ve Ödemeler',
        'İç Denetim','Dijital Pazarlama','Kurumsal İletişim','Marka Yönetimi',
        'Kurumsal Satış','Müşteri Başarısı','Tedarik Zinciri','İdari İşler',
        'Eğitim ve Gelişim','Yetenek Kazanımı','Mobil Uygulama','Backend Sistemleri',
        'Frontend Sistemleri','Yapay Zeka ve Analitik','Ağ Yönetimi','Veri Ambarı',
        'Raporlama','Satın Alma','Lojistik','Güvenlik Operasyonları',
        'Ar-Ge','Tasarım','Topluluk Yönetimi','İş Analizi'
    ]::text[] AS names
)
INSERT INTO department (department_id, name, manager_id, super_department_id)
SELECT g.id,
       COALESCE(dn.names[g.id], 'Birim ' || g.id),
       NULL,
       CASE WHEN g.id = 1 THEN NULL ELSE 1 + floor((g.id - 2) / 4.0)::int END
FROM generate_series(1, :dept_count) AS g(id)
CROSS JOIN dn;

-- -----------------------------------------------------------------------------
-- 2) ÇALIŞANLAR: :emp_count adet
--    * id 1..:dept_count   -> her departmanın "başı" (role >= 2). id = departman.
--    * id 1  -> Ahmet Yılmaz   (FINANCE_ADMIN, dept 1)  — isimli giriş hesabı
--    * id 2  -> Ayşe Kaya      (ADMIN,         dept 2)  — isimli giriş hesabı
--    * id 5  -> Mehmet Demir   (MANAGER,       dept 5)  — isimli giriş hesabı
--    * id 41 -> Emre Arslan    (EMPLOYEE,      dept 5)  — isimli giriş hesabı
--    * diğerleri -> EMPLOYEE, departmanlara round-robin dağıtılır.
--    super_id NULL (sonra atanır). İsimli hesaplar gerçek BCrypt (Password123!),
--    diğerleri DEV placeholder (giriş yapmaları beklenmez).
-- -----------------------------------------------------------------------------
WITH nm AS (
    SELECT
        ARRAY['Ahmet','Mehmet','Mustafa','Ali','Huseyin','Hasan','Ibrahim','Murat',
              'Emre','Burak','Can','Kaan','Kerem','Oguz','Serkan','Tolga',
              'Yusuf','Omer','Furkan','Onur','Baris','Mert','Ayse','Fatma',
              'Zeynep','Elif','Merve','Selin','Deniz','Ceren','Busra','Ebru',
              'Esra','Gamze','Gizem','Hande','Irem','Melis','Nazli','Ozge']::text[] AS fn,
        ARRAY['Yilmaz','Kaya','Demir','Celik','Sahin','Yildiz','Yildirim','Ozturk',
              'Aydin','Ozdemir','Arslan','Dogan','Kilic','Aslan','Cetin','Kara',
              'Koc','Kurt','Ozkan','Simsek','Polat','Korkmaz','Cakir','Erdogan',
              'Gunes','Aksoy','Acar','Bozkurt','Bulut','Guler']::text[] AS ln
)
INSERT INTO employee (employee_id, first_name, last_name, department_id, super_id, role_id, start_date, mail, password_hash)
SELECT
    g.id,
    nv.fnv,
    nv.lnv,
    CASE WHEN g.id <= :dept_count THEN g.id            -- departman başı = kendi id'si
         WHEN g.id = 41            THEN 5              -- Emre -> dept 5
         ELSE 1 + (g.id % :dept_count) END,           -- personel -> round-robin
    NULL,
    CASE WHEN g.id = 1 THEN 4                          -- finance_admin
         WHEN g.id = 2 THEN 3                          -- admin
         WHEN g.id <= :dept_count THEN 2               -- diğer departman başları: manager
         ELSE 1 END,                                   -- personel: employee
    (CURRENT_DATE - ((90 + (g.id * 13) % 2000) * INTERVAL '1 day'))::date,
    CASE g.id
        WHEN 1  THEN 'ahmet.yilmaz@sirket.com'
        WHEN 2  THEN 'ayse.kaya@sirket.com'
        WHEN 5  THEN 'mehmet.demir@sirket.com'
        WHEN 41 THEN 'emre.arslan@sirket.com'
        ELSE translate(lower(nv.fnv || '.' || nv.lnv), 'çğıöşüâî ', 'cgiosuai.')
             || '.' || g.id || '@sirket.com'
    END,
    CASE WHEN g.id IN (1, 2, 5, 41) THEN crypt('Password123!', gen_salt('bf', 10))
         ELSE '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000' END
FROM generate_series(1, :emp_count) AS g(id)
CROSS JOIN nm
CROSS JOIN LATERAL (
    SELECT
        CASE g.id WHEN 1 THEN 'Ahmet' WHEN 2 THEN 'Ayse' WHEN 5 THEN 'Mehmet' WHEN 41 THEN 'Emre'
             ELSE nm.fn[1 + (g.id % array_length(nm.fn, 1))] END AS fnv,
        CASE g.id WHEN 1 THEN 'Yilmaz' WHEN 2 THEN 'Kaya' WHEN 5 THEN 'Demir' WHEN 41 THEN 'Arslan'
             ELSE nm.ln[1 + ((g.id / 7) % array_length(nm.ln, 1))] END AS lnv
) nv;

-- -----------------------------------------------------------------------------
-- 3) Hiyerarşi bağlarını kur
-- -----------------------------------------------------------------------------
-- Her departmanın yöneticisi = aynı id'li çalışan (departman başı)
UPDATE department SET manager_id = department_id;

-- Departman başlarının amiri = üst departmanın başı (super_department_id'li çalışan)
UPDATE employee e
   SET super_id = d.super_department_id
  FROM department d
 WHERE d.manager_id = e.employee_id
   AND d.super_department_id IS NOT NULL;

-- Personelin amiri = kendi departmanının yöneticisi
UPDATE employee e
   SET super_id = d.manager_id
  FROM department d
 WHERE d.department_id = e.department_id
   AND e.employee_id <> d.manager_id;

-- -----------------------------------------------------------------------------
-- 4) TOPLU ÖDEME LİSTELERİ: ~24 aylık COMPLETED parti
-- -----------------------------------------------------------------------------
INSERT INTO payout_batch (description, payment_date, status)
SELECT
    to_char(CURRENT_DATE - ((24 - g.id) * INTERVAL '30 days'), 'YYYY-MM') || ' Dönemi Toplu Geri Ödeme',
    (CURRENT_DATE - ((24 - g.id) * INTERVAL '30 days'))::timestamptz,
    'COMPLETED'
FROM generate_series(1, 24) AS g(id);

-- -----------------------------------------------------------------------------
-- 5) HARCAMALAR: :row_count satır (çalışan + departmanı birlikte, tutarlı)
-- -----------------------------------------------------------------------------
INSERT INTO expense
    (employee_id, department_id, vendor_id, category_id, currency_id, date, price, status)
WITH
    emp AS (
        SELECT array_agg(employee_id   ORDER BY employee_id) AS ids,
               array_agg(department_id ORDER BY employee_id) AS depts
        FROM employee
    ),
    ven AS (SELECT array_agg(vendor_id)   AS ids FROM vendor),
    cat AS (SELECT array_agg(category_id) AS ids FROM category),
    cur AS (SELECT array_agg(currency_id) AS ids FROM currency)
SELECT
    emp.ids[pe.i],
    emp.depts[pe.i],
    ven.ids[1 + floor(random() * array_length(ven.ids, 1))::int],
    cat.ids[1 + floor(random() * array_length(cat.ids, 1))::int],
    cur.ids[1 + floor(random() * array_length(cur.ids, 1))::int],
    timestamptz '2023-01-01 00:00:00+00'
        + random() * (now() - timestamptz '2023-01-01 00:00:00+00'),
    (floor(random() * 500000))::int,
    (ARRAY['PENDING','APPROVED','APPROVED','PAID','PAID','REJECTED'])
        [1 + floor(random() * 6)::int]
FROM generate_series(1, :row_count) AS g(n)
CROSS JOIN emp
CROSS JOIN ven
CROSS JOIN cat
CROSS JOIN cur
CROSS JOIN LATERAL (
    SELECT 1 + floor(random() * array_length(emp.ids, 1))::int AS i, g.n AS nn
) pe;

-- -----------------------------------------------------------------------------
-- 6) ONAYLAR: PENDING olmayan her harcamaya bir onay/ret kaydı
--    reviewed_by: role_id >= 2 (departman başları) arasından rastgele
--    PAID olanlar bir COMPLETED partiye bağlanır; APPROVED olanlar bağlanmaz
--    (böylece "ödeme adayı" listesi = APPROVED & batch_id IS NULL).
-- -----------------------------------------------------------------------------
INSERT INTO expense_approval (expense_id, reviewed_by, reviewed_at, batch_id, note)
WITH rev AS (SELECT array_agg(employee_id) AS ids FROM employee WHERE role_id >= 2),
     bat AS (SELECT array_agg(batch_id)    AS ids FROM payout_batch WHERE status = 'COMPLETED')
SELECT
    e.expense_id,
    rev.ids[1 + floor(random() * array_length(rev.ids, 1))::int],
    e.date + random() * interval '7 days',
    CASE WHEN e.status = 'PAID'
         THEN bat.ids[1 + floor(random() * array_length(bat.ids, 1))::int]
         ELSE NULL END,
    CASE WHEN e.status = 'REJECTED' THEN 'Politika dışı / belge eksik, reddedildi.'
         ELSE 'Politikaya uygundur, onaylandı.' END
FROM expense e
CROSS JOIN rev
CROSS JOIN bat
WHERE e.status IN ('APPROVED', 'REJECTED', 'PAID');

-- -----------------------------------------------------------------------------
-- 7) IDENTITY sekanslarını hizala (explicit id verilen tablolar için)
-- -----------------------------------------------------------------------------
SELECT setval(pg_get_serial_sequence('expense_management.department', 'department_id'),
              (SELECT max(department_id) FROM department));
SELECT setval(pg_get_serial_sequence('expense_management.employee', 'employee_id'),
              (SELECT max(employee_id) FROM employee));

COMMIT;

-- -----------------------------------------------------------------------------
-- 8) İstatistikleri güncelle (EXPLAIN/planner doğru maliyet hesaplasın)
-- -----------------------------------------------------------------------------
ANALYZE expense_management.department;
ANALYZE expense_management.employee;
ANALYZE expense_management.payout_batch;
ANALYZE expense_management.expense;
ANALYZE expense_management.expense_approval;

-- -----------------------------------------------------------------------------
-- 9) Hızlı doğrulama
-- -----------------------------------------------------------------------------
SELECT 'department'       AS tablo, count(*) AS satir FROM department
UNION ALL SELECT 'employee',         count(*) FROM employee
UNION ALL SELECT 'payout_batch',     count(*) FROM payout_batch
UNION ALL SELECT 'expense',          count(*) FROM expense
UNION ALL SELECT 'expense_approval', count(*) FROM expense_approval;
