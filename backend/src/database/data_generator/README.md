# Sentetik Veri Üretici (PostgreSQL Bulk COPY)

Bu uygulama, Kurumsal Harcama Yönetim Sistemi (`expense_management` şeması) için indeks performans testlerinde kullanılmak üzere **250.000+ satır gerçekçi ve ilişkisel bütünlüğü koruyan sentetik veri** üretir ve PostgreSQL `COPY ... FROM STDIN` yöntemiyle saniyeler içinde yükler.

Konum: `backend/src/database/data_generator/`

## Dosya Yapısı

- `app.py`: Tkinter tabanlı masaüstü grafik arayüzü (arka plan iş parçacığı + ilerleme çubuğu).
- `generator.py`: Gerçekçi Türkçe isimler, kategoriye duyarlı fiyat aralıkları ve otomatik kademeli (cascading) tablo üretimi.
- `db.py`: PostgreSQL bağlantı yönetimi, referans tablo CRUD işlemleri ve 25.000'lik parçalar halinde `COPY FROM STDIN` toplu yükleyici.
- `requirements.txt`: Python bağımlılık listesi (`psycopg2-binary`).

## Kurulum ve Çalıştırma

```bash
cd backend/src/database/data_generator
python -m venv .venv
# Windows:
.venv\Scripts\activate
# macOS / Linux:
source .venv/bin/activate

pip install -r requirements.txt
python app.py
```

## Nasıl Çalışır?

1. **Bağlantı ve Canlı Durum:** Üst çubuktan PostgreSQL bağlantı bilgilerini (`localhost`, `5432`, `expense_db`, kullanıcı, şifre, `expense_management`) girip **Bağlantıyı Test Et / Yenile** düğmesine tıkladığında 9 tablonun anlık satır sayıları listelenir.
2. **Referans Verileri (2. Sekme):** Veri üretmeden önce kendi kategorilerini (`category`), satıcılarını (`vendor`) veya para birimlerini (`currency`) tek tıkla ekleyebilir ya da boş tablolar için **Varsayılan Referans Verileri Doldur** düğmesini kullanabilirsin.
3. **Otomatik Kademeli (Cascading) Üretim (1. Sekme):**
   - Kullanıcı yalnızca yüksek seviyeli adetleri seçer (ör. `300.000` harcama, `25` departman, `400` çalışan, `24` ödeme grubu).
   - Uygulama önce eksikse 3–4 kademeli **departman ağacını** ve gerçekçi Türkçe ad/soyad + benzersiz e-posta + rol (`1..4`) dağılımıyla **çalışanları** oluşturur, yöneticisiz departmanlara `manager_id` atar.
   - `PAID` harcamaların bağlanabileceği **tamamlanmış `payout_batch`** kayıtlarını otomatik üretir.
   - Harcama tutarları kategori ve para birimine göre gerçekçi seçilir (ör. `Yiyecek & İçecek`: 150–1.800 TL, `Konaklama`: 2.500–18.000 TL, `Donanım`: 4.000–65.000 TL; USD/EUR için otomatik ölçeklenir).
   - Durumu `APPROVED`, `REJECTED` veya `PAID` olan her harcama için **`expense_approval`** kaydı (harcama sahibinden farklı bir yönetici `reviewed_by`, harcama tarihinden sonraki `reviewed_at` ve anlamlı Türkçe karar notu) otomatik olarak üretilir.
   - İşlem sonunda tüm `IDENTITY` sekansları (`setval`) hizalanır ve isteğe bağlı olarak `ANALYZE` çalıştırılır.

## Performans Notu

Tekli `INSERT` yerine `COPY ... FROM STDIN` (25.000 satırlık bellek-dostu akış parçalarıyla) kullanıldığı için 300.000 `expense` + ~264.000 `expense_approval` (~564.000 satır) yerel PostgreSQL'e ortalama **5–15 saniye** içinde arayüzü dondurmadan yüklenir.
