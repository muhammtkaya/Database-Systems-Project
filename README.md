<div align="center">

<h1>Harcama Yönetim Sistemi</h1>
<p>Şirket içi harcama talebi, rol/departman hiyerarşisine dayalı onay akışı, toplu ödeme ve raporlama için uçtan uca bir veritabanı projesi (BIL372 Veritabanı Sistemleri).</p>

<h4>
    <a href="https://github.com/muhammtkaya/Database-Systems-Project/tree/main/docs/api">API</a>
  <span> · </span>
    <a href="https://github.com/muhammtkaya/Database-Systems-Project/issues/">Hata Bildir</a>
  <span> · </span>
    <a href="https://github.com/muhammtkaya/Database-Systems-Project/issues/">Özellik İste</a>
</h4>

</div>

---

## :bookmark_tabs: Proje Hakkında

Kurumlarda çalışanların iş amaçlı harcamalarının (seyahat, yemek, malzeme, yazılım vb.)
bildirimi, onaylanması ve geri ödenmesi çoğu şirkette hâlâ e-posta ve Excel üzerinden
manuel yürütülür. **Harcama Yönetim Sistemi**, bu süreci merkezi bir PostgreSQL
veritabanı ve katmanlı bir uygulama üzerinde dijitalleştirir:

- **Çalışan**, harcamasını kaydeder ve geri ödeme talebi açar; yalnızca kendi kayıtlarını görür.
- **Yönetici (Manager)**, kendi departmanı ve alt departmanlarındaki (özyinelemeli/recursive kapsam) bekleyen talepleri inceler, onaylar/reddeder.
- **Admin**, bunlara ek olarak kendi departman ağacına yeni çalışan ekler.
- **Finans Yöneticisi (Finance Admin)**, tüm şirketi görür; onaylanan harcamaları **toplu ödeme (payout batch)** listelerine alır, kategori ekler.

Mimari **3 katmanlıdır** ve **API-first** tasarlanmıştır; aynı REST API'nin ileride web
dışındaki istemcilerle (masaüstü/mobil) de kullanılabilmesi hedeflenir. Tüm SQL **elle
yazılmıştır** (ORM yok) — Spring JDBC ile; indeks tasarımı, görünümler (view),
transaction yönetimi, `EXPLAIN` tabanlı maliyet analizi ve veritabanı seviyesinde
rol bazlı yetkilendirme (GRANT/REVOKE) projenin odak noktalarıdır.

### :zap: Öne Çıkan Özellikler

- Rol/departman hiyerarşisine dayalı harcama **onay akışı** (recursive kapsam `WITH RECURSIVE` view ile)
- **Toplu ödeme** listeleri (DRAFT → COMPLETED) ve transaction güvencesi (`@Transactional`)
- Kategori/satıcı/tarih/para birimine göre **raporlama** (pencere fonksiyonları)
- **JWT** tabanlı kimlik doğrulama; şifreler **BCrypt + rastgele salt** ile saklanır
- Veritabanı seviyesinde **GRANT/REVOKE** rolleri (`password_hash` gibi hassas kolonlar view ile gizlenir)
- Büyük veri altında ölçülmüş **indeks performansı** (350.000+ satır, `EXPLAIN (ANALYZE, BUFFERS)`)

### :wrench: Teknolojiler

| Katman | Teknoloji |
|--------|-----------|
| İstemci (Client) | [React 19](https://react.dev/) + [TypeScript](https://www.typescriptlang.org/), [Vite](https://vite.dev/), [TanStack Query](https://tanstack.com/query), React Router |
| Sunucu (Backend) | [Spring Boot](https://spring.io/projects/spring-boot) (Spring JDBC — elle yazılmış SQL), Java 21 |
| Veritabanı | [PostgreSQL](https://www.postgresql.org/) 16+ |

---

## :file_folder: Klasör Düzeni

```
.
├── backend/                     Spring Boot REST API (Java 21, Spring JDBC)
│   └── src/main/java/com/etu/expensemanagement/
│       ├── controller/            REST uç noktaları (HTTP katmanı)
│       ├── service/               iş mantığı, yetki kontrolleri, @Transactional
│       ├── repository/            Spring JDBC — elle yazılmış SQL sorguları
│       ├── model/                 tablo satırlarını temsil eden record'lar
│       ├── dto/                   request/response veri nesneleri
│       ├── security/              JWT üretimi/doğrulaması, oturum açan kullanıcı
│       ├── config/                CORS, PasswordEncoder (BCrypt) yapılandırması
│       ├── exception/             merkezî hata yönetimi
│       └── util/                  yardımcılar (tutar/kuruş dönüşümü, keyset sayfalama)
│
├── frontend/                    React + TypeScript + Vite istemcisi
│   └── src/
│       ├── api/                   client.ts (fetch sarmalayıcı), types.ts, roles.ts
│       ├── components/            ortak bileşenler (Layout vb.)
│       └── pages/                 Login, Dashboard, NewExpense, MyExpenses, History,
│                                  Pending, Payout, Reports, Team, AddEmployee, AddCategory
│
├── database/                    Tüm SQL betikleri (backend'den bağımsız, elle çalıştırılır)
│   ├── create/                    şema tanımı (tablolar, kısıtlar, çekirdek indeksler, view'lar)
│   ├── mock/                      tüm örnek veriyi üreten tek betik (generate_bulk_data.sql)
│   ├── migrate/                   mevcut DB'ye eklenen view/indeks/rol (GRANT-REVOKE) betikleri
│   ├── query/                     karmaşık analitik sorgular (analytical_queries.sql)
│   └── dev_passwords.sql          GELİŞTİRME: placeholder hash'leri bilinen bir şifreye çevirir
│
├── docs/                        API notları, ER & normalizasyon diyagramları, gereksinim belgeleri
└── rapor/                       Dönem sonu raporu (.docx) ve veritabanı kanıtları (kanitlar/)
```

> **Neden `database/` kök seviyede?** Şema/migration/seed betikleri tek bir servisin
> değil, tüm sistemin paylaşılan sözleşmesidir ve psql ile elle çalıştırılır (Maven
> derlemesine dahil değildir). Bu yüzden `backend/` ve `frontend/` ile kardeş olarak
> kök seviyede tutulur.

---

## :computer: Projeyi Kendi Bilgisayarınızda Çalıştırma

> **Not:** Bu bir **ders projesidir**; 7/24 açık bir sunucu / canlı demo adresi **yoktur**.
> Projeyi denemek için araçları kurup veritabanını oluşturmanız gerekir.

### 1. Gereksinimler

| Araç | Sürüm | Not |
|------|-------|-----|
| **Java (JDK)** | 21+ | Backend için |
| **PostgreSQL** | 16+ | Veritabanı (`pgcrypto` eklentisi gerekir — betikler kurar) |
| **Node.js** | 20+ | Frontend için (npm ile birlikte gelir) |

### 2. Veritabanını Hazırlama

PostgreSQL çalışır durumdayken, proje kök dizininden sırasıyla çalıştırın:

```bash
# Veritabanını oluştur
createdb -U postgres expense_db

# Şema: tablolar, kısıtlar, çekirdek indeksler, view'lar ve roller
psql -U postgres -d expense_db -f database/create/2_2Aralık/create_schema.sql

# Tüm örnek veri (TEK KAYNAK): referans (kategori/satıcı/para birimi, yoksa) +
# 40 departman, 2.000 çalışan, 350.000 harcama, onaylar ve toplu ödeme partileri
psql -U postgres -d expense_db -f database/mock/generate_bulk_data.sql

# Ek performans indeksleri ve veritabanı rolleri (GRANT/REVOKE)
psql -U postgres -d expense_db -f database/migrate/3_2Aralık_add_indexes.sql
psql -U postgres -d expense_db -f database/migrate/4_2Aralık_grant_revoke.sql
```

> `generate_bulk_data.sql` tüm mock veriyi tek yerden üretir ve `TRUNCATE` ile başladığı
> için **idempotenttir** (tekrar çalıştırmak çoğaltmaz, sıfırdan kurar). Ölçeği değiştirmek
> için: `-v row_count=500000 -v emp_count=3000 -v dept_count=60`.

**Giriş (test) hesapları** — `generate_bulk_data.sql` aşağıdaki hesapları `Password123!`
şifresiyle (gerçek BCrypt) kurar:

| Rol | E-posta | Şifre |
|-----|---------|-------|
| Finans Yöneticisi | `ahmet.yilmaz@sirket.com` | `Password123!` |
| Admin | `ayse.kaya@sirket.com` | `Password123!` |
| Yönetici | `mehmet.demir@sirket.com` | `Password123!` |
| Çalışan | `emre.arslan@sirket.com` | `Password123!` |

> Yukarıdaki 4 isimli hesap dışındaki ~1.996 sentetik çalışan giriş yapamaz
> (placeholder hash). Hepsini `Password123!` ile açmak için (yalnızca geliştirme,
> 2.000 satırda yavaştır): `psql -U postgres -d expense_db -f database/dev_passwords.sql`.

> **Bağlantı ayarları:** Veritabanı adı/kullanıcı/parola
> `backend/src/main/resources/application.properties` içinden ya da ortam değişkenleriyle
> (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`) değiştirilebilir.
> Varsayılan: `jdbc:postgresql://localhost:5432/expense_db`, kullanıcı `postgres`, boş parola.

### 3. Backend'i Başlatma

```bash
cd backend
mvnw spring-boot:run        # Windows
./mvnw spring-boot:run      # macOS / Linux
```

Backend **http://localhost:8080** adresinde çalışır.

### 4. Frontend'i Başlatma

Yeni bir terminalde:

```bash
cd frontend
npm install        # yalnızca ilk sefer
npm run dev
```

Frontend **http://localhost:5173** adresinde açılır. Tarayıcıdan bu adrese girip
yukarıdaki test hesaplarından biriyle giriş yapın.

### 5. Backend ↔ Frontend Bağlantısı

Portları değiştirirseniz iki dosya uyuşmalıdır:

- `frontend/src/api/client.ts` → `const BASE = 'http://localhost:8080';`
- `backend/src/main/resources/application.properties` → `server.port=8080`
  (ve gerekiyorsa `app.cors.allowed-origins` içine frontend adresini ekleyin)

---

## :white_check_mark: Durum

- [x] PostgreSQL şeması, view'lar, indeksler ve örnek veriler
- [x] Backend: çalışan, harcama, onay, kategori, rapor ve toplu ödeme uç noktaları (Spring JDBC)
- [x] Frontend: Login, Dashboard, Yeni Harcama, Taleplerim, Bekleyenler, Toplu Ödeme, Raporlar, Takım, Çalışan/Kategori Ekle
- [x] JWT tabanlı kimlik doğrulama (BCrypt + salt ile şifre saklama)
- [x] Veritabanı seviyesinde rol bazlı güvenlik (GRANT/REVOKE)
- [x] Büyük veri (350.000+ satır) ve indeks performans ölçümleri
