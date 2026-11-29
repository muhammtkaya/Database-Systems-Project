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

- Çalışanların yaptıkları harcamalar için ödeme talebi açması
- Yöneticilerin bekleyen harcamaları görüntüleyip onaylaması / reddetmesi
- Tedarikçi ve çalışan/departman yönetimi
- SQL ile PostgreSQL üzerinde çalışan katmanlı REST API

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
> Projeyi denemek isteyenlerin gerekli araçları bilgisayarlarına kurup
> veritabanını oluşturması ve örnek verileri yüklemesi gerekir.

### 1. Gereksinimler

| Araç | Sürüm | Not |
|------|-------|-----|
| **Java (JDK)** | 21 veya üzeri | Backend için |
| **PostgreSQL** | 16 veya üzeri | Veritabanı |
| **Node.js** | 20 veya üzeri | Frontend için (npm ile birlikte gelir) |

### 2. Veritabanını Hazırlama

PostgreSQL kurulu ve çalışır durumdayken, `postgres` kullanıcısıyla, komutlar sırasıyla çalıştırılmalı.
Proje klasöründe bulunan hazır SQL scriptleri ile veritabanı otomatik olarak oluşturulur.

```bash
createdb -U postgres expense_db

psql -U postgres -d expense_db -f docs/database/create/1_20Kasım/create_schema.sql

psql -U postgres -d expense_db -f docs/database/mock/1_20Kasım/mock_data.sql
```

> Veritabanı adı, kullanıcı ve parola `backend/src/main/resources/application.properties`
> içinden ya da ortam değişkenleriyle (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`) ayarlanabilir.
> Varsayılan: `jdbc:postgresql://localhost:5432/expense_db`, kullanıcı `postgres`.

> Backend ve Frontend'in seçilen porttan haberleşmesi için aşağıdaki dosyalar düzenlenmelidir:
> client.ts, application.properties

### 3. Backend'i Başlatma

```bash
cd backend

mvnw spring-boot:run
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

### 5. Backend Frontend bağlantısı

frontend/src/api/client.ts dosyasının const BASE = 'http://localhost:8080'; satırı, backend in çalıştığı adrese ayarlanmalı
backend\src\main\resources\application.properties dosyasındaki server.port=8080 satırı ile eşleşmeli

---

## :fire: Yapılacaklar (Todo)

* [x] PostgreSQL şeması ve örnek veriler
* [x] Backend: çalışan ve tedarikçi uç noktaları (Spring JDBC)
* [x] Frontend: temel sayfalar (Login, Dashboard, Yeni Harcama, Bekleyenler, Onaylananlar)
* [ ] Backend: harcama (expense) uç noktalarının JDBC ile yeniden yazılması
* [ ] Gerçek kimlik doğrulama (geçici `X-Dev-Employee-Id` yerine login/JWT)
