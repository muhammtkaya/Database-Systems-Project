-- =============================================================================
-- MOCK DATA - 2_28Kasım şeması için (create/2_28Kasım/create_schema.sql)
-- -----------------------------------------------------------------------------
-- Önkoşul: create_schema.sql çalıştırılmış olmalı. role tablosu (1..4) zaten
-- create_schema.sql içinde eklenir; burada tekrar eklenmez.
-- Çalıştırma: psql -d expense_db -f mock_data.sql
-- Tüm INSERT'ler ON CONFLICT ile idempotenttir (tekrar çalıştırmak güvenlidir).
-- password_hash değerleri GERÇEK DEĞİLDİR; sadece NOT NULL kısıtını doldurmak
-- için kullanılan sabit bir yer tutucudur (giriş doğrulaması yapılamaz).
-- =============================================================================

SET search_path TO expense_management;

-- -----------------------------------------------------------------------------
-- 1. DEPARTMENT (3 kademeli hiyerarşi; manager_id çalışanlardan SONRA atanır)
-- -----------------------------------------------------------------------------
INSERT INTO department (department_id, name, manager_id, super_department_id) VALUES
    (1, 'Genel Müdürlük',      NULL, NULL),
    (2, 'Bilgi Teknolojileri', NULL, 1),
    (3, 'Finans',              NULL, 1),
    (4, 'Pazarlama',           NULL, 1),
    (5, 'Yazılım Geliştirme',  NULL, 2)
ON CONFLICT (department_id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 2. EMPLOYEE (20 kişi, 4 kademeli ağaç; role_id ile yetki)
--    Roller: 1=employee, 2=manager, 3=admin, 4=finance_admin
--    101 finance_admin | 102-104 admin | 105-108 manager | 109-120 employee
-- -----------------------------------------------------------------------------
INSERT INTO employee
    (employee_id, first_name, last_name, department_id, super_id, role_id, start_date, mail, password_hash) VALUES
    (101, 'Ahmet',  'Yılmaz',   1, NULL, 4, '2020-01-15', 'ahmet.yilmaz@sirket.com',   '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (102, 'Ayşe',   'Kaya',     2, 101,  3, '2020-06-10', 'ayse.kaya@sirket.com',      '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (103, 'Zeynep', 'Çelik',    3, 101,  3, '2020-09-20', 'zeynep.celik@sirket.com',   '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (104, 'Can',    'Öztürk',   4, 101,  3, '2021-02-14', 'can.ozturk@sirket.com',     '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (105, 'Mehmet', 'Demir',    5, 102,  2, '2021-05-01', 'mehmet.demir@sirket.com',   '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (106, 'Elif',   'Aydın',    2, 102,  2, '2021-07-12', 'elif.aydin@sirket.com',     '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (107, 'Burak',  'Şahin',    3, 103,  2, '2021-10-01', 'burak.sahin@sirket.com',    '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (108, 'Selin',  'Yıldız',   4, 104,  2, '2022-01-18', 'selin.yildiz@sirket.com',   '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (109, 'Emre',   'Arslan',   5, 105,  1, '2022-04-22', 'emre.arslan@sirket.com',    '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (110, 'Deniz',  'Koç',      5, 105,  1, '2022-06-10', 'deniz.koc@sirket.com',      '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (111, 'Merve',  'Kurt',     5, 105,  1, '2022-08-15', 'merve.kurt@sirket.com',     '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (112, 'Oğuz',   'Özkan',    2, 106,  1, '2023-01-09', 'oguz.ozkan@sirket.com',     '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (113, 'Ece',    'Şimşek',   2, 106,  1, '2023-03-03', 'ece.simsek@sirket.com',     '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (114, 'Murat',  'Polat',    2, 106,  1, '2023-05-11', 'murat.polat@sirket.com',    '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (115, 'Gizem',  'Korkmaz',  3, 107,  1, '2023-07-05', 'gizem.korkmaz@sirket.com',  '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (116, 'Kaan',   'Çetin',    3, 107,  1, '2023-09-20', 'kaan.cetin@sirket.com',     '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (117, 'Buse',   'Aksoy',    3, 107,  1, '2024-01-14', 'buse.aksoy@sirket.com',     '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (118, 'Tarık',  'Güneş',    4, 108,  1, '2024-04-01', 'tarik.gunes@sirket.com',    '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (119, 'Ceren',  'Yalçın',   4, 108,  1, '2024-08-17', 'ceren.yalcin@sirket.com',   '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000'),
    (120, 'Onur',   'Kılıç',    4, 108,  1, '2025-01-25', 'onur.kilic@sirket.com',     '$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000')
ON CONFLICT (employee_id) DO NOTHING;

-- 2b. Departman yöneticileri (manager_id) - çalışanlar oluştuktan sonra atanır.
UPDATE department AS d
SET manager_id = m.mgr
FROM (VALUES (1, 101), (2, 102), (3, 103), (4, 104), (5, 105)) AS m(dept, mgr)
WHERE d.department_id = m.dept;

-- -----------------------------------------------------------------------------
-- 3. CATEGORY
-- -----------------------------------------------------------------------------
INSERT INTO category (category_id, name) VALUES
    (1, 'Yiyecek & İçecek'),
    (2, 'Ulaşım'),
    (3, 'Konaklama'),
    (4, 'Yazılım & Lisans'),
    (5, 'Donanım'),
    (6, 'Eğitim'),
    (7, 'Ofis Giderleri'),
    (8, 'Pazarlama')
ON CONFLICT (category_id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 4. CURRENCY (name = ana birim, decimal_name = alt birim)
-- -----------------------------------------------------------------------------
INSERT INTO currency (currency_id, name, decimal_name) VALUES
    (1, 'Türk Lirası',      'Kuruş'),
    (2, 'Amerikan Doları',  'Sent'),
    (3, 'Euro',             'Sent')
ON CONFLICT (currency_id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 5. VENDOR (20 satıcı)
-- -----------------------------------------------------------------------------
INSERT INTO vendor (vendor_id, name) VALUES
    (1, 'AWS Cloud Services'),
    (2, 'Türk Hava Yolları'),
    (3, 'Ofis Kırtasiye A.Ş.'),
    (4, 'Google Ads'),
    (5, 'Microsoft Azure'),
    (6, 'Pegasus Hava Yolları'),
    (7, 'Hilton Otelleri'),
    (8, 'Meta Business'),
    (9, 'LinkedIn Talent Solutions'),
    (10, 'Turkcell Kurumsal'),
    (11, 'Hepsiburada Kurumsal'),
    (12, 'Trendyol Kurumsal'),
    (13, 'Yurtiçi Kargo'),
    (14, 'Aras Kargo'),
    (15, 'Shell Filo Yönetimi'),
    (16, 'Opet Kurumsal'),
    (17, 'Sodexo Yemek Kartı'),
    (18, 'Multinet Up'),
    (19, 'Atlassian Software'),
    (20, 'Zoom Video Communications')
ON CONFLICT (vendor_id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 6. PAYOUT_BATCH (PAID harcamaların bağlı olduğu tamamlanmış ödeme listesi)
-- -----------------------------------------------------------------------------
INSERT INTO payout_batch (batch_id, description, payment_date, status) VALUES
    (1, 'Eylül 2026 toplu geri ödeme', TIMESTAMPTZ '2026-09-30 17:00:00+03', 'COMPLETED')
ON CONFLICT (batch_id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 7. EXPENSE (price = kuruş/sent cinsinden INT)
--    department_id her zaman çalışanın departmanı ile aynıdır.
--    1-12  PENDING  | 13-20 APPROVED | 21-24 REJECTED | 25-30 PAID
-- -----------------------------------------------------------------------------
INSERT INTO expense
    (expense_id, employee_id, department_id, vendor_id, category_id, currency_id, date, price, status) VALUES
    -- PENDING (onay bekliyor)
    (1,  109, 5, 1,  4, 1, TIMESTAMPTZ '2026-11-20 09:30:00+03', 150000, 'PENDING'),
    (2,  110, 5, 20, 4, 2, TIMESTAMPTZ '2026-11-21 11:00:00+03',   4500, 'PENDING'),
    (3,  111, 5, 19, 4, 3, TIMESTAMPTZ '2026-11-22 14:15:00+03',   9900, 'PENDING'),
    (4,  112, 2, 1,  4, 1, TIMESTAMPTZ '2026-11-19 10:00:00+03', 230000, 'PENDING'),
    (5,  113, 2, 5,  4, 2, TIMESTAMPTZ '2026-11-18 16:40:00+03',  12000, 'PENDING'),
    (6,  115, 3, 3,  7, 1, TIMESTAMPTZ '2026-11-20 08:20:00+03',  75050, 'PENDING'),
    (7,  116, 3, 17, 1, 1, TIMESTAMPTZ '2026-11-23 12:00:00+03',  45000, 'PENDING'),
    (8,  118, 4, 4,  8, 1, TIMESTAMPTZ '2026-11-17 09:00:00+03', 500000, 'PENDING'),
    (9,  119, 4, 8,  8, 2, TIMESTAMPTZ '2026-11-22 13:30:00+03',  25000, 'PENDING'),
    (10, 120, 4, 2,  2, 1, TIMESTAMPTZ '2026-11-24 07:45:00+03', 180000, 'PENDING'),
    (11, 109, 5, 7,  3, 1, TIMESTAMPTZ '2026-11-25 19:00:00+03', 320000, 'PENDING'),
    (12, 114, 2, 10, 7, 1, TIMESTAMPTZ '2026-11-26 10:10:00+03',  60000, 'PENDING'),
    -- APPROVED (onaylandı)
    (13, 109, 5, 1,  4, 1, TIMESTAMPTZ '2026-10-05 09:00:00+03', 140000, 'APPROVED'),
    (14, 110, 5, 6,  2, 1, TIMESTAMPTZ '2026-10-06 10:00:00+03',  85000, 'APPROVED'),
    (15, 112, 2, 5,  4, 2, TIMESTAMPTZ '2026-10-07 11:00:00+03',  15000, 'APPROVED'),
    (16, 115, 3, 3,  7, 1, TIMESTAMPTZ '2026-10-08 12:00:00+03',  42000, 'APPROVED'),
    (17, 118, 4, 4,  8, 1, TIMESTAMPTZ '2026-10-09 13:00:00+03', 300000, 'APPROVED'),
    (18, 116, 3, 13, 2, 1, TIMESTAMPTZ '2026-10-10 14:00:00+03',  30000, 'APPROVED'),
    (19, 113, 2, 9,  6, 1, TIMESTAMPTZ '2026-10-11 15:00:00+03', 120000, 'APPROVED'),
    (20, 120, 4, 15, 2, 1, TIMESTAMPTZ '2026-10-12 16:00:00+03',  95000, 'APPROVED'),
    -- REJECTED (reddedildi)
    (21, 109, 5, 7,  3, 1, TIMESTAMPTZ '2026-10-13 09:00:00+03', 900000, 'REJECTED'),
    (22, 112, 2, 11, 5, 1, TIMESTAMPTZ '2026-10-14 10:00:00+03', 450000, 'REJECTED'),
    (23, 118, 4, 8,  8, 2, TIMESTAMPTZ '2026-10-15 11:00:00+03',  80000, 'REJECTED'),
    (24, 116, 3, 3,  7, 1, TIMESTAMPTZ '2026-10-16 12:00:00+03',  22000, 'REJECTED'),
    -- PAID (onaylandı ve toplu ödemeyle ödendi - batch 1)
    (25, 110, 5, 1,  4, 1, TIMESTAMPTZ '2026-09-01 09:00:00+03', 130000, 'PAID'),
    (26, 112, 2, 5,  4, 2, TIMESTAMPTZ '2026-09-02 10:00:00+03',  14000, 'PAID'),
    (27, 115, 3, 17, 1, 1, TIMESTAMPTZ '2026-09-03 11:00:00+03',  38000, 'PAID'),
    (28, 118, 4, 4,  8, 1, TIMESTAMPTZ '2026-09-04 12:00:00+03', 275000, 'PAID'),
    (29, 119, 4, 2,  2, 1, TIMESTAMPTZ '2026-09-05 13:00:00+03', 160000, 'PAID'),
    (30, 113, 2, 20, 4, 2, TIMESTAMPTZ '2026-09-06 14:00:00+03',   5500, 'PAID')
ON CONFLICT (expense_id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 8. EXPENSE_APPROVAL (yalnızca karara bağlanmış harcamalar: APPROVED/REJECTED/PAID)
--    reviewed_by: harcamayı inceleyen yönetici (kendi harcamasını onaylayamaz).
--    batch_id: yalnızca PAID harcamalarda doludur (batch 1).
-- -----------------------------------------------------------------------------
INSERT INTO expense_approval (expense_id, reviewed_by, reviewed_at, batch_id, note) VALUES
    -- APPROVED
    (13, 105, TIMESTAMPTZ '2026-10-05 15:00:00+03', NULL, 'Uygundur.'),
    (14, 105, TIMESTAMPTZ '2026-10-06 16:00:00+03', NULL, 'Uygundur.'),
    (15, 102, TIMESTAMPTZ '2026-10-07 17:00:00+03', NULL, 'Lisans yenileme onaylandı.'),
    (16, 103, TIMESTAMPTZ '2026-10-08 17:30:00+03', NULL, 'Uygundur.'),
    (17, 104, TIMESTAMPTZ '2026-10-09 18:00:00+03', NULL, 'Kampanya bütçesi onaylandı.'),
    (18, 107, TIMESTAMPTZ '2026-10-10 18:30:00+03', NULL, 'Uygundur.'),
    (19, 101, TIMESTAMPTZ '2026-10-11 19:00:00+03', NULL, 'Eğitim gideri onaylandı.'),
    (20, 101, TIMESTAMPTZ '2026-10-12 19:30:00+03', NULL, 'Uygundur.'),
    -- REJECTED
    (21, 105, TIMESTAMPTZ '2026-10-13 15:00:00+03', NULL, 'Konaklama limiti aşıldı.'),
    (22, 102, TIMESTAMPTZ '2026-10-14 16:00:00+03', NULL, 'Donanım talebi reddedildi, stok mevcut.'),
    (23, 104, TIMESTAMPTZ '2026-10-15 17:00:00+03', NULL, 'Kampanya bütçesi onaylanmadı.'),
    (24, 101, TIMESTAMPTZ '2026-10-16 18:00:00+03', NULL, 'Fiş/fatura eksik.'),
    -- PAID (önce onaylandı, sonra batch 1 ile ödendi)
    (25, 105, TIMESTAMPTZ '2026-09-01 15:00:00+03', 1, 'Onaylandı.'),
    (26, 102, TIMESTAMPTZ '2026-09-02 16:00:00+03', 1, 'Onaylandı.'),
    (27, 103, TIMESTAMPTZ '2026-09-03 17:00:00+03', 1, 'Onaylandı.'),
    (28, 104, TIMESTAMPTZ '2026-09-04 18:00:00+03', 1, 'Onaylandı.'),
    (29, 101, TIMESTAMPTZ '2026-09-05 19:00:00+03', 1, 'Onaylandı.'),
    (30, 101, TIMESTAMPTZ '2026-09-06 20:00:00+03', 1, 'Onaylandı.')
ON CONFLICT (expense_id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 9. IDENTITY SEKANSLARINI HİZALA
--    Yukarıda açık (explicit) id verildiği için GENERATED BY DEFAULT sekansları
--    ilerlemez; backend yeni kayıt eklerken çakışma yaşamaması için güncellenir.
-- -----------------------------------------------------------------------------
SELECT setval(pg_get_serial_sequence('department',   'department_id'), COALESCE((SELECT MAX(department_id) FROM department), 1));
SELECT setval(pg_get_serial_sequence('employee',     'employee_id'),   COALESCE((SELECT MAX(employee_id)   FROM employee), 1));
SELECT setval(pg_get_serial_sequence('category',     'category_id'),   COALESCE((SELECT MAX(category_id)   FROM category), 1));
SELECT setval(pg_get_serial_sequence('currency',     'currency_id'),   COALESCE((SELECT MAX(currency_id)   FROM currency), 1));
SELECT setval(pg_get_serial_sequence('vendor',       'vendor_id'),     COALESCE((SELECT MAX(vendor_id)     FROM vendor), 1));
SELECT setval(pg_get_serial_sequence('payout_batch', 'batch_id'),      COALESCE((SELECT MAX(batch_id)      FROM payout_batch), 1));
SELECT setval(pg_get_serial_sequence('expense',      'expense_id'),    COALESCE((SELECT MAX(expense_id)    FROM expense), 1));
