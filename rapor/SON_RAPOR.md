# Harcama Yönetim Sistemi — Son Rapor

**Ders:** BIL372 Veritabanı Sistemleri
**Kurum:** TOBB Ekonomi ve Teknoloji Üniversitesi — Bilgisayar Mühendisliği Bölümü
**Teslim Tarihi:** 3 Aralık 2026

**Grup Üyeleri:**
- Muhammet Furkan Kaya — 231101014
- Hamza Boyraz — 231101010
- Mohammad Safa Khormaly — 241110084

---

## 1. Gerçek Dünya Probleminin Tanımı

Kurumlarda çalışanların iş amaçlı yaptığı harcamaların (seyahat, yemek, malzeme,
cepten yapılan masraflar vb.) bildirimi, onaylanması ve geri ödenmesi süreçleri
çoğu şirkette hâlâ **e-posta ve elektronik tablolar (Excel)** üzerinden manuel
yürütülmektedir. Bu yöntem; harcamaların incelenme sürecinin fazla zaman alması,
mükerrer (çift) kayıtların oluşması, politikaları ihlal eden harcamaların gözden kaçması,
uzun vadede izlenebilirliğin düşük olması, şirket genelinde yapılan harcamalar hakkında
raporlama yapılamaması sorunlarına yol açmaktadır.

**Harcama Yönetim Sistemi**, bu süreci merkezi bir veritabanı üzerinde
dijitalleştirir: çalışanlar harcamalarını kaydeder, yöneticiler rol ve departman
hiyerarşisine göre bekleyen kayıtları inceler, onaylar/reddeder, onaylanan cepten harcamalar toplu
ödeme listelerine aktarılır ve her kademeye (çalışan, departman yöneticisi,
finans, üst yönetim) uygun raporlar sunulur.

**Miniworld / Domain:** Kurumsal harcama ve geri ödeme yönetimi.
**Ölçek gerekçesi:** Orta-büyük bir şirkette yıllar boyunca biriken kayıtlar,
`expense` ve `expense_approval` tablolarını hızla milyonlarca satıra taşır.
Bu nedenle indeksleme ve sorgu maliyeti optimizasyonu kritik önemdedir.

## 2. Gereksinim Analizi

Gereksinimler, ayrı bir **Yazılım Gereksinim Spesifikasyonu (SRS)** dokümanında
MoSCoW yöntemiyle önceliklendirilmiştir. Özet:

### 2.1 Kullanıcı Sınıfları (Roller)
| Rol | Yetki özeti |
|-----|-------------|
| **Çalışan (employee)** | Yalnızca kendi harcamalarını ekler/görüntüler, geri ödeme talebi açar |
| **Departman Yöneticisi (manager)** | Kendi departmanı ve alt departmanlarının (recursive) harcamalarını görür/onaylar |
| **Admin** | Yönetici yetkileri + departmanına yeni çalışan ekleme |
| **Finans Yöneticisi (finance_admin)** | Tüm şirket geneli görüntüleme, onay, toplu ödeme listesi, kategori/çalışan ekleme |

### 2.2 Fonksiyonel Gereksinimler
**Olmazsa Olmaz — Faz 1**
- **REQ-01** Mail + şifre ile giriş; rol bazlı sayfa erişimi (kayıt ekranı yok)
- **REQ-02** Elle harcama girişi (tarih, para birimi, tutar, kategori, satıcı)
- **REQ-03** Yönetici onay paneli / bekleyen talep kuyruğu
- **REQ-04** Yetkili kullanıcıların yeni çalışan eklemesi
- **REQ-05** Cepten harcama geri ödeme talebi
- **REQ-06** Onaylı harcamaların periyodik toplu ödeme listelerine aktarımı
- **REQ-07/08/09** Çalışan, departman (recursive) ve şirket geneli görsel raporlar

**Olmalı/Olabilir — Faz 2**
- **REQ-10** Tutar/departman/para birimi/kategori ölçütlerine göre onay yönlendirmesi
- **REQ-11** Otomatik politika denetimi ve geri bildirimi (limit aşımı, yasaklı kategori)
- **REQ-12** Mükerrer kayıt kontrolü (aynı tarih, tutar ve satıcı bilgilerine sahip harcamaların tespiti)

**Olabilir -- Faz 3**
- **REQ-13** E-posta üzerinden otomatik onay/durum bildirimi
- **REQ-14** OCR ile fiş ve fatura görsellerinden otomatik veri tarama ve doldurma
- **REQ-15** Dijital fatura ayrıştırma (e-Fatura / e-Arşiv XML ve PDF verilerinin otomatik okunması)
- **REQ-16** Yüksek tutarlı harcamalar veya iş seyahatleri için ön onay talebi mekanizması

### 2.3 Fonksiyonel Olmayan Gereksinimler
- **NFR-01** RBAC + TLS 1.3 ile şifreli iletişim
- **NFR-02** Değiştirilemez denetim izi (audit trail)
- **NFR-03** Sayfa/liste yanıtı ort. < 2 sn; ağır işler asenkron
- **NFR-04** KVKK ve VUK uyumluluğu

## 3. Kavramsal Tasarım (EER)

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/docs/database/diagrams/ER/DBMS_ER.png | Şekil 3.1 — Harcama Yönetim Sistemi EER diyagramı

**Varlıklar (Entity) ve öz nitelikleri (özet):**
- `role` (role_id, name, description)
- `department` (department_id, name, manager_id, super_department_id)
- `employee` (employee_id, first_name, last_name, mail, password_hash, start_date, …)
- `category` (category_id, name) — `vendor` (vendor_id, name) — `currency` (currency_id, name, decimal_name)
- `payout_batch` (batch_id, description, payment_date, status)
- `expense` (expense_id, date, price, status, … + 5 yabancı anahtar)
- `expense_approval` (expense_id, reviewed_by, reviewed_at, batch_id, note)

**İlişkiler ve yapısal kısıtlar (kardinalite / katılım):**
- `employee` **ait** `department` — N:1, çalışan tarafı **tam katılım** (zorunlu).
- `employee` **sahip** `role` — N:1, zorunlu.
- `employee` → `employee` (**özbaşvuru**, `super_id`): yönetici hiyerarşisi, N:1, kısmi.
- `department` → `department` (**özbaşvuru**, `super_department_id`): departman ağacı
  (recursive), N:1, kısmi.
- `department` **yönetilir** `employee` (`manager_id`): 1:1/1:N, kısmi.
- `expense` **yapan** `employee`, **ait** `department`, **satıcı** `vendor`,
  **kategori** `category`, **birim** `currency` — hepsi N:1, tam katılım.
- `expense` — `expense_approval`: **1:1**, `expense_approval` *tanımlayıcı olarak
  bağımlı (zayıf) varlık* gibi davranır (PK = expense_id, `ON DELETE CASCADE`).
- `payout_batch` **gruplar** `expense_approval` — 1:N, kısmi (batch_id NULL olabilir).

**Rol modeli (genelleştirme notu):** `employee` tek varlık olarak tutulur; roller
(`employee`/`manager`/`admin`/`finance_admin`) ayrı alt-tip tabloları yerine
`role_id` ile **rol tablosu** üzerinden modellenmiştir. `role_id >= 2` gibi sıralı
yetki kontrolü bu sayede basit tutulur (EER'de özelleştirme yerine rol-tabanlı yaklaşım).

## 4. Mantıksal Tasarım ve Şema Diyagramı

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/relational_diagram.png | Şekil 4.1 — İlişkisel şema diyagramı (tablolar, birincil/yabancı anahtarlar)

### 4.1 Tablolar (özet)
| Tablo | Birincil Anahtar | Öne çıkan yabancı anahtarlar |
|-------|------------------|------------------------------|
| `role` | role_id | — |
| `department` | department_id | super_department_id→department, manager_id→employee |
| `employee` | employee_id | department_id, super_id→employee, role_id |
| `category` | category_id | — |
| `vendor` | vendor_id | — |
| `currency` | currency_id | — |
| `payout_batch` | batch_id | — |
| `expense` | expense_id | employee_id, department_id, vendor_id, category_id, currency_id |
| `expense_approval` | expense_id | reviewed_by→employee, batch_id→payout_batch |

### 4.2 Normalizasyon (1NF → BCNF)

Tablolar, baştan normalize edilmiş şekilde tasarlanmıştır:

**1NF (atomiklik):** Tüm sütunlar atomik değer taşır; tekrar eden grup veya çok-değerli
alan yoktur. Örn. harcamanın kategorisi/satıcısı serbest metin olarak değil, ayrı
tablolara yabancı anahtarla bağlanır. Her tablonun birincil anahtarı vardır. ✔

**2NF (kısmi bağımlılık yok):** Tüm tablolarda birincil anahtar **tek sütundur**
(`expense_id`, `employee_id`, …). Bileşik anahtar bulunmadığından, anahtarın bir
parçasına bağımlılık tanımsızdır; 2NF kendiliğinden sağlanır. ✔

**3NF (geçişli bağımlılık yok):** Anahtar-dışı bir özniteliğin başka bir anahtar-dışı
özniteliğe bağımlılığı yoktur. Tekrar edebilecek tanım alanları (`category.name`,
`vendor.name`, `currency.name`, `role.name`) kendi tablolarına çıkarılmış ve
`expense`'ten yalnızca yabancı anahtarla referans verilmiştir — böylece ad bilgisi
`expense`'te tekrar etmez ve güncelleme/silme anomalileri önlenir. ✔

**BCNF:** Her tablodaki her fonksiyonel bağımlılığın sol tarafı bir aday anahtardır.
Örnek FD'ler:
- `expense`: `expense_id → (employee_id, department_id, vendor_id, category_id, currency_id, date, price, status)` — belirleyici birincil anahtar. ✔
- `employee`: `employee_id → (…)` ve `mail → employee_id` (mail UNIQUE → aday anahtar); her iki belirleyici de aday anahtar olduğundan BCNF korunur. ✔
- `expense_approval`: `expense_id → (reviewed_by, reviewed_at, batch_id, note)`. ✔

**Bilinçli tasarım kararları:**
- `expense_approval`'ın `expense`'ten ayrılması: onay/ret yalnızca bazı harcamalarda
  olur; bu alanları `expense`'e koymak çok sayıda NULL üretirdi. 1:1 ayrı tablo bunu önler.
- `price` kuruş (tamsayı) olarak tutulur — kayan nokta yuvarlama hatalarından kaçınmak için.

**Fonksiyonel bağımlılık (FD) diyagramları:**

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/docs/database/normalization/functionalDependencyDiagrams/png/fd_1_islem_tablolari.png | Şekil 4.2 — İşlem tabloları (expense, expense_approval) fonksiyonel bağımlılıkları

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/docs/database/normalization/functionalDependencyDiagrams/png/fd_2_organizasyon_bcnf.png | Şekil 4.3 — Organizasyon tabloları (employee, department) — BCNF

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/docs/database/normalization/functionalDependencyDiagrams/png/fd_3_referans_tablolari.png | Şekil 4.4 — Referans tabloları (category, vendor, currency, role)

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/docs/database/normalization/functionalDependencyDiagrams/png/fd_4_3nf_normalizasyon.png | Şekil 4.5 — 3NF normalizasyon adımı

## 5. Tasarımın Uyarlanması

### 5.1 Mimari ve Erişim (2/3 Katman + JDBC)
Sistem **üç katmanlı** mimaridedir:
1. **Sunum katmanı:** React + TypeScript + Vite (SPA).
2. **Uygulama katmanı:** Spring Boot 3.5 REST API; iş kuralları ve yetkilendirme.
3. **Veri katmanı:** PostgreSQL; erişim **Spring JDBC / JDBC sürücüsü** ile
   **elle yazılmış SQL** üzerinden (ORM değil).

### 5.2 Uyarlanan Ortam (Donanım / Yazılım / VTYS)
| Bileşen | Bilgi |
|---------|-------|
| VTYS | PostgreSQL 18 (yerel cluster, `C:\Users\ASUS\pgdata`) |
| Backend | Java 21, Spring Boot 3.5.0, Spring JDBC |
| Frontend | React + TypeScript, Vite, Node.js 20+ |
| İşletim Sistemi | Windows 11 Home Single Language (10.0.26300) |
| Donanım | Intel Core i7-1165G7 (4 çekirdek / 8 iş parçacığı, 2.80 GHz); 16 GB RAM; ~1 TB NVMe SSD (INTEL SSDPEKNW010T8) |

### 5.3 Tabloların Oluşturulması
`database/create/2_2Aralık/create_schema.sql` — 9 tablo; birincil
anahtarlar, yabancı anahtarlar, `CHECK` kısıtları (ör. `price >= 0`,
`status IN (...)`) ve yabancı anahtar silme kuralları (`ON DELETE RESTRICT`,
`SET NULL`, `CASCADE`) iş mantığına göre tanımlıdır.

### 5.4 Görünümler (VIEW)
Veritabanında 5 görünüm tanımlıdır
(`database/migrate/3_2Aralık_add_views.sql`):

| View | Amaç |
|------|------|
| `v_expense_detail` | 6 tablolu harcama detay JOIN'ini (employee, department, vendor, category, currency, approval) tek yerde toplar |
| `v_employee_directory` | `password_hash`'i gizler; departman + rol adını ve `is_manager` türetilmiş alanını verir |
| `v_department_hierarchy` | Özyinelemeli (WITH RECURSIVE) departman alt-ağacı; recursive yetki kapsamı bu view ile çözülür |
| `v_eligible_payout_expense` | Onaylı ve henüz toplu ödemeye bağlanmamış harcamalar |
| `v_payout_batch_summary` | Toplu ödeme listelerini kalem sayısıyla özetler |

### 5.5 Veri Yükleme (Bulk/Batch)
İndeks performansının ölçülebilmesi için ana işlem tablolarına **toplu (set-based)**
sentetik veri üretilmiştir. Üretim scripti: `database/mock/generate_bulk_data.sql`
— tek bir `BEGIN/COMMIT` işleminde eski organizasyon + işlem verisini `TRUNCATE` edip
sıfırdan üretir (referans tabloları role/category/vendor/currency korunur), bu yüzden
tekrar çalıştırmak veriyi çoğaltmaz.

**Yöntem:** Tekli INSERT'ler yerine tek bir `INSERT ... SELECT` ifadesi kullanılır;
`generate_series` satırları sürer, yabancı anahtarlar mevcut tablolardan
(`employee`, `vendor`, `category`, `currency`) rastgele seçilir. Her çalışan kendi
departmanıyla birlikte seçilerek `expense.department_id` ile `employee.department_id`
tutarlı tutulur. `random()`'ın her satır için yeniden değerlendirilmesi, satır
üreticisine korelasyon (`LATERAL`) verilerek garanti edilir. Önce **40 departman**
(4'lü hiyerarşik ağaç) ve **2.000 çalışan** üretilir; harcamalar tüm çalışanlara
dağıtılarak her çalışana gerçekçi sayıda (ortalama ~175) harcama düşmesi sağlanır.

**Sonuç (yerel ortamda ölçüldü, veritabanında doğrulandı — Ek A.1):**
| Tablo | Üretilen satır | Not |
|-------|----------------|------|
| `department` | 40 | 4'lü hiyerarşik ağaç (WITH RECURSIVE ile çözülür) |
| `employee` | 2.000 | ~%75 employee, kalanı manager/admin/finance_admin |
| `expense` | 350.000 | tek `INSERT ... SELECT`, ~40 sn (toplam yükleme) |
| `expense_approval` | 291.611 | PENDING olmayan her harcamaya bir onay |
| `payout_batch` | 24 | aylık COMPLETED geri ödeme partileri |

Yükleme sonrası `ANALYZE` ile planlayıcı istatistikleri güncellenir.
Status dağılımı ağırlıklıdır (yakl. %33 APPROVED, %33 PAID, %17 PENDING, %17 REJECTED).
Çalışan başına harcama: min 121 / ortalama 175 / maks 222 (tek kişiye yığılma yok).

### 5.6 İndeksler
`expense`, sistemin en büyük (350.000 satır) ve en sık sorgulanan tablosudur; üç
sık-kullanım ("sıcak yol") deseni için üç **bileşik (composite) indeks** tanımlıdır
(`database/create/2_2Aralık/create_schema.sql` ve
`database/migrate/3_2Aralık_add_indexes.sql`):

| Index | Sütunlar | Hızlandırdığı operasyon | Hizmet ettiği sorgu |
|-------|----------|-------------------------|---------------------|
| `ix_expense_status_dept_date` | (status, department_id, date, expense_id) | Eşitlik filtresi + sıralama (filter+sort) | Yönetici onay kuyruğu: `WHERE status=? AND department_id IN (...) ORDER BY date` |
| `ix_expense_status_date` | (status, date, expense_id) | Eşitlik filtresi + sıralama | Finans/tüm şirket tarihçesi: `WHERE status=? ORDER BY date` |
| `ix_expense_employee_date` | (employee_id, date, expense_id) | Eşitlik filtresi + ters sıralama | "Taleplerim": `WHERE employee_id=? ORDER BY date DESC` |

**Nasıl fayda sağlarlar?** Sütun sırası "önce eşitlik/IN, sonra ORDER BY" prensibiyle
seçilmiştir. Böylece tek bir indeks taraması hem **WHERE filtresini** (indeksin baş
sütunları) hem de **ORDER BY sıralamasını** (indeks zaten sıralı tuttuğundan) karşılar;
ayrı bir sıralama (sort) adımı gerekmez ve `LIMIT`'li sorgularda yalnızca gereken ilk
birkaç satır okunur. `expense_id`'nin indekse eklenmesi, aynı `date` değerli satırlarda
kararlı (deterministik) sıralama ve keyset sayfalama sağlar. Etkinin ölçümü §5.7'dedir.

Ödeme-adayı listesi ve onay JOIN'leri için `expense_approval` üzerinde
`ix_approval_batch_id` ve `ix_approval_unbatched` (kısmi indeks), analitik için ise
örtücü (covering, `INCLUDE`) indeksler aynı migrate scriptinde tanımlıdır.

### 5.7 Sorgu Tasarımları ve Maliyet Analizi

#### 5.7.1 İndeks testinin yöntemi
İndekslerin performansa etkisini ölçmek için her sıcak-yol sorgusu **aynı** veri ve
makinede iki kez çalıştırılmıştır: (a) planlayıcı serbest — indeks **açık**;
(b) indeks erişimleri kapatılarak — `SET enable_indexscan=off; enable_bitmapscan=off;
enable_indexonlyscan=off` → indeks **kapalı** (tam tarama zorlanır). Her iki durumda
da `EXPLAIN (ANALYZE, BUFFERS)` kullanılmış, önbellek ısıtıldıktan sonra (warm cache)
ölçüm alınmıştır — böylece fark yalnızca erişim yöntemidir, disk/cache durumu değil.
Ortam: Intel Core i7-1165G7, 16 GB RAM, NVMe SSD, PostgreSQL 18; `expense` = 350.000
satır (≈ 3.362 sayfa / ~26 MB). Ham `EXPLAIN` çıktıları **Ek A.2**'dedir.

#### 5.7.2 İndeks olmadan çok yavaşlayan sorgular
Aşağıdaki üç sorgu da `expense` tablosunda çalışır. İndeks kapalıyken üçü de tabloyu
baştan sona **`Parallel Seq Scan`** ile okur (satır başına değil, **3.362 sayfanın
tamamı**), filtreyi uygular (satırların büyük kısmını eler — "Rows Removed by Filter")
ve ardından `top-N heapsort` ile sıralar. İndeks açıkken aynı sonuç, yalnızca gereken
birkaç sayfadan tek `Index Scan` ile ve **ayrı sıralama adımı olmadan** gelir:

| Sorgu (`expense` tablosu) | İndeks AÇIK (plan · süre) | İndeks KAPALI (plan · süre) | Hızlanma |
|---|---|---|---|
| **A** — Yönetici onay kuyruğu `status='PENDING' AND department_id=2 … LIMIT 20` | `Index Scan (ix_expense_status_dept_date)` · **0,128 ms** | `Parallel Seq Scan` + `top-N heapsort` · **40,6 ms** | **≈ 318×** |
| **B** — Finans tarihçesi `status='APPROVED' … LIMIT 50` | `Index Scan (ix_expense_status_date)` · **0,135 ms** | `Parallel Seq Scan` + `top-N heapsort` · **98,7 ms** | **≈ 731×** |
| **C** — "Taleplerim" `employee_id=41 ORDER BY date DESC … LIMIT 50` | `Index Scan Backward (ix_expense_employee_date)` · **0,078 ms** | `Parallel Seq Scan` + `top-N heapsort` · **152,4 ms** | **≈ 1954×** |

#### 5.7.3 Disk erişimi (buffer / sayfa) karşılaştırması
`EXPLAIN (ANALYZE, BUFFERS)`'taki `shared hit`, sorgunun dokunduğu 8 KB'lik sayfa
(buffer) sayısıdır — yani fiili veri erişim miktarı. İndeks, erişilen sayfa sayısını
iki büyüklük mertebesi azaltır:

| Sorgu | İndeks AÇIK (sayfa) | İndeks KAPALI (sayfa) | Azalma |
|---|---|---|---|
| A | 23 (~0,18 MB) | 3.362 (~26 MB) | ~146× |
| B | 53 (~0,41 MB) | 3.362 (~26 MB) | ~63× |
| C | 53 (~0,41 MB) | 3.362 (~26 MB) | ~63× |

İndeks kapalıyken her sorgu, yalnızca birkaç satır döndürse de (LIMIT 20–50) **tüm
tabloyu** (3.362 sayfa) okumak zorundadır; indeks açıkken erişim birkaç on sayfaya
iner. Hızlanmanın iki kaynağı budur: (1) çok daha az sayfa okuma (I/O), ve
(2) sıralamanın indeksten "bedava" gelmesi (ayrı `heapsort` yok).

#### 5.7.4 Karmaşık analitik sorgular
**5 karmaşık (non-trivial) analitik sorgu** tanımlanmıştır
(`database/query/analytical_queries.sql`); her biri 3+ tablo JOIN, alt
sorgu ve GROUP BY/HAVING veya pencere fonksiyonu içerir. Süreler aynı makinede,
`expense` = 350.000 satır üzerinde `EXPLAIN (ANALYZE)` ile ölçülmüştür:

| # | Sorgu | Kullanılan teknik | Çalışma süresi |
|---|-------|-------------------|----------------|
| 1 | Kategori bazında harcama payı (% within currency) | 3 tablo JOIN + GROUP BY + `SUM() OVER (PARTITION BY)` | **352 ms** |
| 2 | Para birimi başına ilk 5 satıcı | JOIN + GROUP BY + `RANK() OVER` + dış alt sorgu | **515 ms** |
| 3 | Aylık trend + önceki aya göre değişim | Alt sorgu + `LAG() OVER` | **443 ms** |
| 4 | Ortalama departman harcamasının üzerindekiler | 3 JOIN + GROUP BY + HAVING + iç içe alt sorgu | **331 ms** |
| 5 | Recursive departman kapsamında ilk 10 çalışan | 4 JOIN + özyinelemeli view (alt sorgu) + GROUP BY + LIMIT | **383 ms** |

**Yorum — indeks ne zaman işe yarar, ne zaman yaramaz?** Bu beş sorgu `APPROVED+PAID`
durumundaki ~233 bin satırı (tablonun ~2/3'ü) toplar; bu kadar geniş bir kümede seçici
indeks taraması değil, `Seq Scan` + hash tabanlı toplama (`HashAggregate`) optimaldir
ve planlayıcı doğru biçimde bunu seçer. Yani indeksler **az satır döndüren seçici
(OLTP) sıcak-yol** sorgularında (§5.7.2–5.7.3: onay kuyruğu, taleplerim, tarihçe)
çarpıcı hızlanma sağlar; tablonun büyük kısmını tarayan analitik toplamalarda ise
tam tarama zaten doğru seçimdir. Sorgu 5'in ham planı **Ek A.5**'tedir.

### 5.8 Transaction Yönetimi
Birbirine bağımlı tabloların birlikte güncellendiği işlemler (ör. onay + ödeme
grubuna ekleme) `@Transactional` ile atomik yürütülür; hata durumunda tüm işlem
geri alınır (ROLLBACK). Harcama onaylama akışında batch mekanizması bu güvence
altında çalışır.

### 5.9 Veritabanı Seviyesinde Rol Bazlı Güvenlik (GRANT/REVOKE)
Yetkilendirme yalnızca uygulama katmanında değil, **veritabanı seviyesinde** de
tanımlıdır (`database/migrate/4_2Aralık_grant_revoke.sql`). Uygulama
rollerine karşılık 4 DB grup rolü oluşturulur ve en az yetki (least privilege)
ilkesiyle yetkilendirilir:

| DB rolü | Özet yetki |
|---------|------------|
| `app_employee` | `expense` SELECT/INSERT; referans tabloları SELECT; **`employee` tablosuna erişemez**, yalnızca `v_employee_directory` view'ı (password_hash gizli) |
| `app_manager` | `app_employee` + `expense` UPDATE, `expense_approval` SELECT/INSERT/UPDATE, `v_department_hierarchy` |
| `app_admin` | `app_manager` + `employee` INSERT/UPDATE (yeni çalışan), `category` INSERT |
| `app_finance_admin` | `app_admin` + `payout_batch` SELECT/INSERT/UPDATE + şema geneli SELECT |

Önce `REVOKE ALL ... FROM PUBLIC` ile varsayılan-reddet uygulanır, sonra her role
gereken yetki verilir. Roller `GRANT app_employee TO app_manager` gibi
**kalıtımla** üst üste binmiştir.

**Demo ile doğrulandı (`SET ROLE`):**
- `app_employee` → `SELECT password_hash FROM employee` → **`permission denied`** (hassas kolon korundu)
- `app_employee` → `SELECT ... FROM v_employee_directory` → **OK** (hash alanı yok)
- `app_employee` → `INSERT INTO payout_batch` → **`permission denied`**
- `app_finance_admin` → `INSERT INTO payout_batch` → **OK**

### 5.10 Kimlik Doğrulama (JWT)
Giriş `POST /api/auth/login` ile mail + şifre karşılığında imzalı bir JWT döndürür.
Yanlış şifre ve bilinmeyen mail aynı mesajı ve aynı yanıt süresini verir (her iki
durumda da BCrypt çalıştırılır) — böylece hangi mail'lerin kayıtlı olduğu sızmaz.
Sonraki tüm istekler `Authorization: Bearer <token>` taşır; `JwtAuthInterceptor`
her isteği doğrular ve `/api/auth/login` dışındaki tüm uçlar korumalıdır (REQ-01).

**Şifre saklama (BCrypt + salt):** Şifreler düz metin olarak tutulmaz; her biri
BCrypt (cost = 10) ile ve **satır başına rastgele bir salt** ile hash'lenerek
saklanır (`password_hash`). BCrypt tek yönlüdür; hash'ten düz şifre geri elde
edilemez. Rastgele salt sayesinde, aynı şifreyi kullanan iki kullanıcının hash'i
bile farklı olur; bu hem önceden hesaplanmış sözlük (rainbow table) saldırılarını
etkisiz kılar hem de hangi kullanıcıların aynı şifreyi paylaştığını gizler.
Girişte saklanan hash içindeki salt okunup kullanıcının girdiği şifre aynı salt
ile yeniden hash'lenerek karşılaştırılır (NFR-01 ile uyumlu).

## 6. Uygulama Program Tanıtımı ve Örnek Kullanım

Uygulama üç katmanlı çalışır: React arayüzü, Spring Boot REST API ve PostgreSQL.
Aşağıda roller bazında temel akışların ekran görüntüleri verilmiştir.

### 6.1 Giriş ve Kimlik Doğrulama
Kullanıcı kurumsal mail ve şifresiyle giriş yapar; başarılı girişte rolüne uygun
menü yüklenir. Hatalı girişte, kayıtlı mail'leri sızdırmayan ortak bir hata mesajı
döner.

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/ui/ss01.png | Şekil 6.1 — Giriş ekranı (mail + şifre) [REQ-01]

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/ui/ss02.png | Şekil 6.2 — Hatalı giriş: "Invalid email or password" (kullanıcı sızdırmayan mesaj)

### 6.2 Çalışan İşlemleri
Çalışan; panelinden kendi bilgilerini görür, yeni gider açar, taleplerini ve
raporlarını izler.

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/ui/ss03.png | Şekil 6.3 — Çalışan paneli; role göre sınırlı menü [REQ-01]

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/ui/ss04.png | Şekil 6.4 — Gider açma formu ve başarı bildirimi [REQ-02]

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/ui/ss05.png | Şekil 6.5 — Taleplerim: durum rozetleriyle kişisel harcamalar [REQ-05/07]

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/ui/ss06.png | Şekil 6.6 — Çalışan raporu: dönem/kategori kırılımı ve satıcı filtresi [REQ-07]

### 6.3 Yönetici İşlemleri
Departman yöneticisi bekleyen talepleri inceleyip onaylar/reddeder ve kendi
departman alt-ağacının (recursive) raporlarını görür.

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/ui/ss07.png | Şekil 6.7 — Onay bekleyen gider kuyruğu (Onayla/Reddet) [REQ-03]

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/ui/ss08.png | Şekil 6.8 — Departman raporu (recursive kapsam) [REQ-08]

### 6.4 Çalışan Ekleme ve Yetki Denetimi
Yetkili kullanıcı yeni çalışan ekler. Sistem, kendi departman ağacı dışına ekleme
ve kendinden yüksek rol atama girişimlerini veritabanı/uygulama kurallarıyla reddeder.

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/ui/ss09.png | Şekil 6.9 — Çalışan ekleme (başarılı): "Eklendi: Hamza Tahterevan (#154)" [REQ-04]

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/ui/ss10.png | Şekil 6.10 — Yetki denetimi: yetki dışı departmana ekleme reddi

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/ui/ss11.png | Şekil 6.11 — Yetki denetimi: kendinden yüksek rol atama reddi

### 6.5 Finans İşlemleri
Finans yöneticisi şirket geneli raporları görür ve onaylı giderlerden toplu ödeme
listeleri oluşturur.

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/ui/ss12.png | Şekil 6.12 — Şirket geneli rapor; para birimi başına toplamlar [REQ-09]

@@IMG: c:/Users/ASUS/Desktop/SelfWork/HarcamaYonetimProjesi/rapor/kanitlar/ui/ss13.png | Şekil 6.13 — Toplu ödeme: uygun (onaylı, partiye alınmamış) giderler [REQ-06]

## 7. Sonuç

Proje, kurumsal harcama yönetimini merkezi bir PostgreSQL veritabanı ve üç katmanlı
bir uygulama ile uçtan uca dijitalleştirmiştir. Gereksinim analizinden (SRS, MoSCoW)
başlayarak kavramsal (EER) ve mantıksal tasarım (1NF→BCNF normalizasyonu) yapılmış;
tasarım 9 tablo, 5 görünüm ve amaca yönelik indekslerle PostgreSQL üzerinde
uyarlanmıştır. Rol/departman hiyerarşisi, dinamik onay akışı, toplu ödeme ve
`@Transactional` ile atomik işlem güvencesi gerçeklenmiştir.

Büyük veri altında performans somut olarak gösterilmiştir: 40 departman ve 2.000
çalışana dağıtılmış **350.000** satır harcama (+291.611 onay) toplu (set-based)
sentetik veri yüklenmiş; indeksin tek bir sıcak-yol sorgusundaki etkisi
`EXPLAIN (ANALYZE, BUFFERS)` ile ölçülerek **0,078 ms ↔ 152 ms (~1950×)** süre ve
**53 ↔ 3.362 sayfa (~63×)** disk erişimi farkı gözlemlenmiştir. 3+ tablo JOIN, alt sorgu ve pencere fonksiyonu içeren beş karmaşık
analitik sorgu tasarlanıp maliyet planlarıyla birlikte raporlanmıştır. Güvenlik
tarafında veritabanı seviyesinde rol bazlı yetkilendirme (GRANT/REVOKE), BCrypt +
rastgele salt ile şifre saklama ve JWT tabanlı kimlik doğrulama uygulanmıştır.

Faz 1 kapsamındaki tüm "olmazsa olmaz" fonksiyonel gereksinimler (REQ-01…REQ-09)
karşılanmıştır. Sonraki fazlarda otomatik politika denetimi, mükerrer kayıt kontrolü,
e-posta/Teams bildirimleri ve OCR ile fatura ayrıştırma planlanmaktadır.

## 8. Referanslar

1. PostgreSQL 18 Belgeleri — https://www.postgresql.org/docs/
2. Spring Boot 3.5 ve Spring Framework (Spring JDBC) Referans Dokümantasyonu — https://docs.spring.io/
3. Elmasri, R. & Navathe, S. B. *Fundamentals of Database Systems*, 7. baskı, Pearson.
4. React ve Vite Resmî Dokümantasyonu — https://react.dev/ , https://vite.dev/
5. Proje Yazılım Gereksinim Spesifikasyonu (SRS) — `docs/requirements/Gereksinim_Dokumani.docx`
