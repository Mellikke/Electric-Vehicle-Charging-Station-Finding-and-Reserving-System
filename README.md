#  ŞarjBul – Elektrikli Araç Şarj İstasyonu Bulma ve Rezervasyon Sistemi

Web Tasarımı ve Programlama (BLM22441) dönem projesi · 2026–2027 Güz

Elektrikli araç sürücülerinin konuma ve soket tipine göre şarj istasyonu arayıp zaman dilimi rezervasyonu yaptığı ve istasyonları değerlendirdiği bir sistem. İşletmeciler şarj ünitelerinin fiyatlarını ve durumlarını yönetir, rezervasyon taleplerini onaylar. İstasyon konum ve soket bilgileri **Open Charge Map API**'sinden alınır.

##  Canlı adres (AWS EC2)

| Sayfa | Adres |
|---|---|
| Uygulama (React) | http://SUNUCU_IP:8080 |
| Yönetici paneli (Thymeleaf) | http://SUNUCU_IP:8080/admin |

## Teknolojiler

| Katman | Teknoloji |
|---|---|
| Arka uç | Java 21, Spring Boot 3.5 (Web, Data JPA, Security, Validation) |
| Gömülü sayfa | Thymeleaf (server-side rendering) – yönetici paneli |
| Dinamik sayfalar | React 19 + Vite, React Router, Axios |
| Veritabanı | MySQL 8 (yerelde Docker, sunucuda MySQL Server) |
| Harici API | Open Charge Map |
| Yayınlama | AWS EC2 (Ubuntu 24.04) |

## Roller

| Rol | Giriş | Yapabildikleri |
|---|---|---|
| **Kullanıcı** | React – Kullanıcı girişi | Kayıt olma, istasyon arama, rezervasyon, iptal, "Geldim", "Şarjı bitir", şarj geçmişi, yorum ve puan, profil |
| **İşletmeci** | React – Yetkili girişi | Kullanıcının yapabildiği her şey + atandığı istasyonların ünite fiyatı ve durumunu yönetme, rezervasyon taleplerini onaylama/reddetme |
| **Yönetici (Admin)** | Thymeleaf – `/admin` | Kullanıcı ekleme, rol değiştirme, silme; işletmeciye istasyon atama; Open Charge Map'ten şehir bazlı istasyon içe aktarma; rezervasyonları ve kayıtları görüntüleme |

Yönetici hesabı uygulama ilk açıldığında `AdminInitializer` tarafından otomatik oluşturulur.

## Rezervasyon akışı

```
Kullanıcı talep oluşturur ──► PENDING (onay bekliyor)
   │                             ├─ İşletmeci onaylar ──► APPROVED
   │                             ├─ İşletmeci reddeder ──► REJECTED
   │                             └─ 15 dk içinde karar yok ──► REJECTED (otomatik)
   ├─ Kullanıcı iptal eder ──► CANCELLED
APPROVED
   ├─ Kullanıcı "Geldim" der (başlangıçtan ±15 dk) ──► IN_PROGRESS
   └─ 15 dk içinde gelinmezse ──► NO_SHOW (otomatik)
IN_PROGRESS
   ├─ Kullanıcı "Şarjı bitir" der ──► COMPLETED + şarj kaydı (kWh ve ücret hesaplanır)
   └─ Süre dolarsa ──► COMPLETED (otomatik)
```

- Rezervasyonlar 15 dakikalık zaman dilimlerinde ve en fazla 7 gün sonrası için yapılır.
- Süre seçenekleri: DC (hızlı) için 15–60 dk, AC için 60–240 dk.
- Aynı ünitede çakışan rezervasyon yapılamaz.
- Otomatik durum geçişlerini `@Scheduled` ile her dakika çalışan `ReservationScheduler` yapar.
- Enerji = güç (kW) × süre (saat); ücret = enerji × kWh fiyatı.

## Veritabanı tabloları

| Tablo | Açıklama | İlişkiler |
|---|---|---|
| `users` | Kullanıcılar (rol: ADMIN / USER / OPERATOR) | – |
| `stations` | Şarj istasyonları (OCM'den) | `operator` → users (çoka-bir) |
| `connector_types` | Soket tipleri (Type 2, CCS vb.), AC/DC | – |
| `charging_units` | İstasyondaki şarj üniteleri, güç, kWh fiyatı, durum | → stations, → connector_types (çoka-bir) |
| `reservations` | Rezervasyonlar | → users, → charging_units (çoka-bir) |
| `charging_logs` | Tamamlanan şarjlar, enerji ve ücret | → users, → charging_units (çoka-bir), → reservations (bire-bir) |
| `reviews` | İstasyon yorumları ve puanları | → users, → stations (çoka-bir) |

CRUD örnekleri: kayıt, rezervasyon ve yorum oluşturma; listeleme ve arama; ünite fiyatı, profil, yorum ve rol güncelleme; yorum ve kullanıcı silme.

## REST API (React ↔ Spring Boot)

| Metot | Adres | Erişim |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login`, `/api/auth/logout` | Herkes |
| GET | `/api/auth/me` | Giriş yapmış |
| GET | `/api/stations`, `/api/stations/{id}`, `/api/stations/cities`, `/api/stations/connector-types` | Herkes |
| GET / POST | `/api/stations/{id}/reviews` | Okuma herkes, yazma kullanıcı |
| PUT / DELETE | `/api/reviews/{id}` | Yorumun sahibi |
| POST | `/api/reservations` | Kullanıcı |
| GET | `/api/reservations/my`, `/api/charging-logs/my` | Kullanıcı |
| POST | `/api/reservations/{id}/cancel`, `/check-in`, `/finish` | Rezervasyonun sahibi |
| GET / PUT | `/api/profile`, `/api/profile/password` | Kullanıcı |
| GET | `/api/operator/stations`, `/api/operator/reservations` | İşletmeci |
| PUT | `/api/operator/units/{id}` | İşletmeci |
| POST | `/api/operator/reservations/{id}/approve`, `/reject` | İşletmeci |

## Güvenlik

- Spring Security ile oturum (session) tabanlı kimlik doğrulama, şifreler BCrypt ile saklanır.
- Rol hiyerarşisi: `OPERATOR > USER`.
- `/admin/**` sadece ADMIN, `/api/operator/**` sadece OPERATOR, diğer `/api/**` giriş yapmış kullanıcı içindir.
- Yetkisiz API isteklerine 401/403 döner; React tarafında `ProtectedRoute` ile sayfa erişimi kontrol edilir.
- İşletmeci sadece kendisine atanmış istasyonların ünite ve rezervasyonlarını yönetebilir.

## Klasör yapısı

```
backend/                     Spring Boot uygulaması (port 8080)
  src/main/java/com/example/backend/
    entity/                  JPA entity'leri (veritabanı tabloları)
    repository/              Spring Data JPA repository'leri
    service/                 İş mantığı (rezervasyon, istasyon, içe aktarma, yorum…)
    controller/api/          React için REST API (/api/**)
    controller/web/          Thymeleaf admin paneli ve React yönlendirmesi
    dto/                     İstek/yanıt nesneleri
    config/                  Güvenlik, zamanlayıcı, admin oluşturma
    external/                Open Charge Map API istemcisi
    exception/               API hata yönetimi
  src/main/resources/
    templates/admin/         Thymeleaf şablonları
frontend/                    React uygulaması (port 5173)
  src/pages/                 Sayfalar (kullanıcı ve işletmeci)
  src/components/            Ortak bileşenler (menü, korumalı rota, yorumlar…)
  src/context/               Oturum bilgisi (AuthContext)
  src/services/api.js        Backend'e istek atan Axios nesnesi
```

## Yerelde çalıştırma

1. Docker'da MySQL container'ını başlat (host port **3307**, veritabanı `aracsarj_db`).
2. Backend: IntelliJ'den `BackendApplication` çalıştırılır (http://localhost:8080).
3. Frontend:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   Uygulama: http://localhost:5173 · Admin paneli: http://localhost:8080/admin
4. İlk kurulumda admin panelinden **Open Charge Map'ten istasyon çek** ile şehir seçilerek istasyonlar eklenir.

## Yayınlama

Tek jar üretmek için `./build.sh` kullanılır; React build'i jar'ın içine girer ve tek adresten hem React, hem API, hem Thymeleaf sunulur. AWS EC2 kurulum adımları: [DEPLOY.md](DEPLOY.md)