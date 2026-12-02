-- =============================================================================
-- MIGRATION: Veritabanı seviyesinde ROL BAZLI ERİŞİM GÜVENLİĞİ (GRANT/REVOKE)
-- -----------------------------------------------------------------------------
-- BIL372 — proje tanımı: "Veritabanı seviyesinde rol bazlı erişim güvenliğinin
-- (örneğin admin, müşteri) oluşturulması ve yetkilendirme haklarının (GRANT/REVOKE)
-- tanımlanması."
--
-- Yaklaşım (A + C):
--   A) Uygulama rollerine (employee/manager/admin/finance_admin) karşılık gelen
--      4 DB grup rolü; her birine tablo/view bazında asgari yetki (least privilege).
--   C) Çalışan rolü, hassas `password_hash` kolonunu barındıran `employee` tablosuna
--      DEĞİL, bu kolonu gizleyen `v_employee_directory` VIEW'ına erişir.
--
-- NOT: Grup rolleri NOLOGIN'dir (doğrudan bağlanılamaz). Üretimde uygulama düşük
--      yetkili bir LOGIN rolüyle bağlanıp giren kullanıcının rolüne göre `SET ROLE`
--      yapar (Faz 2). Bu script yetki KATMANINI veritabanında tanımlar; demo'da
--      `SET ROLE ...` ile etkisi gösterilebilir (dosya sonundaki örnek).
--
-- Çalıştırma: psql -d expense_db -f 4_2Aralık_grant_revoke.sql
-- Tekrar çalıştırılması güvenlidir (idempotent).
-- =============================================================================

SET search_path TO expense_management;

-- -----------------------------------------------------------------------------
-- 1) Grup rollerini oluştur (yoksa)
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_employee')      THEN CREATE ROLE app_employee      NOLOGIN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_manager')       THEN CREATE ROLE app_manager       NOLOGIN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_admin')         THEN CREATE ROLE app_admin         NOLOGIN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_finance_admin') THEN CREATE ROLE app_finance_admin NOLOGIN; END IF;
END $$;

-- -----------------------------------------------------------------------------
-- 2) Önce her şeyi PUBLIC'ten geri al (deny-by-default)
-- -----------------------------------------------------------------------------
REVOKE ALL ON ALL TABLES    IN SCHEMA expense_management FROM PUBLIC;
REVOKE ALL ON ALL SEQUENCES IN SCHEMA expense_management FROM PUBLIC;
REVOKE ALL ON SCHEMA expense_management FROM PUBLIC;

-- Tüm uygulama rolleri şemayı "görebilmeli" (USAGE) ama içinde yetkileri sınırlı
GRANT USAGE ON SCHEMA expense_management
    TO app_employee, app_manager, app_admin, app_finance_admin;

-- Dizi (SERIAL) kullanımı: INSERT yapan roller id üretebilsin
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA expense_management
    TO app_employee, app_manager, app_admin, app_finance_admin;

-- -----------------------------------------------------------------------------
-- 3) ÇALIŞAN (app_employee) — en dar yetki
--    - Kendi harcamasını girer; referans listelerini okur.
--    - `employee` TABLOSUNA erişemez (password_hash gizli); yalnızca güvenli VIEW.
-- -----------------------------------------------------------------------------
GRANT SELECT, INSERT          ON expense           TO app_employee;
GRANT SELECT                  ON category, vendor, currency, department TO app_employee;
GRANT SELECT                  ON v_employee_directory TO app_employee;  -- (C) password_hash gizli
GRANT SELECT                  ON v_expense_detail     TO app_employee;

-- -----------------------------------------------------------------------------
-- 4) YÖNETİCİ (app_manager) — çalışan yetkileri + onay akışı
--    - Harcama durumunu günceller (onay/ret), onay kaydı yazar.
--    - Recursive departman kapsamı view'ını okur (REQ-08).
-- -----------------------------------------------------------------------------
GRANT app_employee TO app_manager;                 -- kalıtım: çalışanın tüm okuma yetkileri
GRANT UPDATE                  ON expense            TO app_manager;      -- status değişimi
GRANT SELECT, INSERT, UPDATE  ON expense_approval   TO app_manager;
GRANT SELECT                  ON v_department_hierarchy TO app_manager;

-- -----------------------------------------------------------------------------
-- 5) ADMIN (app_admin) — yönetici yetkileri + çalışan ekleme
-- -----------------------------------------------------------------------------
GRANT app_manager TO app_admin;
GRANT SELECT, INSERT, UPDATE  ON employee           TO app_admin;        -- yeni çalışan (REQ-04)
GRANT INSERT                  ON category           TO app_admin;

-- -----------------------------------------------------------------------------
-- 6) FİNANS YÖNETİCİSİ (app_finance_admin) — şirket geneli + toplu ödeme
-- -----------------------------------------------------------------------------
GRANT app_admin TO app_finance_admin;
GRANT SELECT, INSERT, UPDATE  ON payout_batch       TO app_finance_admin;
GRANT SELECT                  ON v_eligible_payout_expense, v_payout_batch_summary TO app_finance_admin;
-- Finans tüm raporları görebilir
GRANT SELECT ON ALL TABLES IN SCHEMA expense_management TO app_finance_admin;

-- -----------------------------------------------------------------------------
-- 7) (Opsiyonel) Uygulamanın bağlanacağı düşük yetkili LOGIN rolü.
--    Üretimde application.properties bu rolü kullanır; istek başına SET ROLE yapılır.
--    Şifreyi ortam değişkeninden verin; burada örnek olarak bırakılmıştır.
-- -----------------------------------------------------------------------------
-- DO $$ BEGIN
--   IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='expense_app') THEN
--     CREATE ROLE expense_app LOGIN PASSWORD 'CHANGE_ME';
--   END IF;
-- END $$;
-- GRANT app_employee, app_manager, app_admin, app_finance_admin TO expense_app;

-- =============================================================================
-- DEMO / DOĞRULAMA — yetki katmanının etkisini göstermek için (yorumda):
--
--   SET ROLE app_employee;
--   SELECT password_hash FROM expense_management.employee LIMIT 1;
--   -- ERROR: permission denied for table employee   (C: hassas kolon korundu)
--   SELECT * FROM expense_management.v_employee_directory LIMIT 1;  -- OK (hash yok)
--   INSERT INTO expense_management.payout_batch(description,status)
--        VALUES ('x','DRAFT');
--   -- ERROR: permission denied for table payout_batch (çalışan ödeme listesi açamaz)
--   RESET ROLE;
-- =============================================================================
