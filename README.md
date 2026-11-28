<div align="center">

<h1>Harcama Yönetim Sistemi</h1>
<p>Şirket içi harcama talebi, onay akışı ve raporlama için uçtan uca bir veritabanı projesi (BIL372 Veritabanı Sistemleri).</p>

<h4>
    <a href="https://github.com/muhammtkaya/Database-Systems-Project/tree/main/docs/api">API</a>
  <span> · </span>
    <a href="https://github.com/muhammtkaya/Database-Systems-Project/issues/">Hata Bildir</a>
  <span> · </span>
    <a href="https://github.com/muhammtkaya/Database-Systems-Project/issues/">Özellik İste</a>
</h4>

</div>

### :zap: Özellikler

- Çalışanların harcama talebi oluşturması (tutar, tedarikçi, açıklama)
- Yöneticilerin bekleyen harcamaları onaylaması / reddetmesi
- Tedarikçi (vendor) ve çalışan/departman yönetimi
- Elle yazılmış SQL ile PostgreSQL üzerinde çalışan katmanlı REST API

### :wrench: Teknolojiler

<details open>
  <summary>İstemci (Client)</summary>
  <ul>
    <li><a href="https://react.dev/">React</a> + <a href="https://www.typescriptlang.org/">TypeScript</a></li>
    <li><a href="https://vite.dev/">Vite</a></li>
  </ul>
</details>

<details open>
  <summary>Sunucu (Backend)</summary>
  <ul>
    <li><a href="https://spring.io/projects/spring-boot">Spring Boot</a> (Spring JDBC — elle yazılmış SQL)</li>
    <li>Java 21+</li>
  </ul>
</details>

<details open>
  <summary>Veritabanı</summary>
  <ul>
    <li><a href="https://www.postgresql.org/">PostgreSQL</a></li>
  </ul>
</details>

---

## :computer: Projeyi Kendi Bilgisayarınızda Çalıştırma

> **Not:** Bu bir **ders projesidir** ve 7/24 açık bir sunucumuz / canlı demo adresimiz **yoktur**.
> Projeyi denemek isteyenlerin aşağıdaki araçları kendi bilgisayarlarına kurup
> veritabanını oluşturması ve örnek verileri yüklemesi gerekir.

### 1. Gereksinimler

Aşağıdakilerin kurulu olması gerekir:

| Araç | Sürüm | Not |
|------|-------|-----|
| **Java (JDK)** | 21 veya üzeri | Backend için |
| **PostgreSQL** | 16 veya üzeri | Veritabanı |
| **Node.js** | 20 veya üzeri | Frontend için (npm ile birlikte gelir) |
| **Git** | — | Depoyu klonlamak için |

### 2. Veritabanını Hazırlama

PostgreSQL kurulu ve çalışır durumdayken, `postgres` kullanıcısıyla:

```bash
# 1) Veritabanını oluştur
createdb -U postgres expense_db

# 2) Şemayı (tablolar) yükle
psql -U postgres -d expense_db -f docs/database/create/1_20Kasım/create_schema.sql

# 3) Örnek (mock) verileri yükle
psql -U postgres -d expense_db -f docs/database/mock/1_20Kasım/mock_data.sql
```

> Veritabanı adı, kullanıcı ve parola `backend/src/main/resources/application.properties`
> içinden ya da ortam değişkenleriyle (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`) ayarlanabilir.
> Varsayılan: `jdbc:postgresql://localhost:5432/expense_db`, kullanıcı `postgres`.

### 3. Backend'i Başlatma

```bash
cd backend

# Windows (PowerShell / CMD):
.\mvnw.cmd spring-boot:run

# Linux / macOS / Git Bash:
./mvnw spring-boot:run
```

Backend **http://localhost:8080** adresinde çalışır.

### 4. Frontend'i Başlatma

Yeni bir terminalde:

```bash
cd frontend
npm install        # yalnızca ilk sefer
npm run dev
```

Frontend **http://localhost:5173** adresinde açılır. Tarayıcıdan bu adrese girin.

### 5. Giriş

Login ekranında çalışan ID'si olarak örnek verideki bir ID girin
(ör. **`101`** — Ahmet Yılmaz, yönetici). Çalışan ID'leri `101`'den başlar.

---

## :fire: Yapılacaklar (Todo)

* [x] PostgreSQL şeması ve örnek veriler
* [x] Backend: çalışan ve tedarikçi uç noktaları (Spring JDBC)
* [x] Frontend: temel sayfalar (Login, Dashboard, Yeni Harcama, Bekleyenler, Onaylananlar)
* [ ] Backend: harcama (expense) uç noktalarının JDBC ile yeniden yazılması
* [ ] Gerçek kimlik doğrulama (geçici `X-Dev-Employee-Id` yerine login/JWT)
