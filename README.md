# Kampüs Dolabı

BAİBÜ öğrencilerine özel kıyafet satış, takas ve
kiralama platformu.

## Projenin Amacı

Üniversite öğrencilerinin kullanmadıkları kıyafetleri
değerlendirmelerini, ekonomik alışveriş yapmalarını ve
sürdürülebilir tüketim alışkanlıkları kazanmalarını sağlamak.

## Teknolojiler

- Java 25
- JavaFX
- Spring Boot
- Spring Security
- MySQL
- Maven
- REST API
- JDBC ve JPA
- BCrypt
- Git ve GitHub

## Geliştirilen Backend Modülleri

- Kullanıcı kaydı ve giriş
- E-posta doğrulama
- Şifre sıfırlama
- Oturum ve rol yönetimi
- Üniversite, fakülte ve bölüm yönetimi
- Kullanıcı profilleri
- Takip ve engelleme
- İlan ve fotoğraf yönetimi
- Favoriler ve yorumlar
- Sanal cüzdan
- Satış ve sipariş yönetimi
- Takas işlemleri
- Kiralama, depozito ve iade
- Mesajlaşma
- Bildirimler
- Reels ve keşfet
- Şikâyet ve itiraz yönetimi
- Yönetici paneli servisleri
- İçerik moderasyonu
- Kullanıcı yaptırımları

## Proje Yapısı

    KampusDolabi/
    |-- client/           JavaFX masaüstü uygulaması
    |-- server/           Spring Boot REST API
    |-- database/
    |   |-- schema/       SQL kurulum dosyaları
    |   |-- test-data/    Geliştirme test verileri
    |-- docs/             Proje belgeleri
    |-- .github/          GitHub yapılandırmaları
    |-- README.md

## Sistem Mimarisi

    JavaFX Client
          |
       REST API
          |
    Spring Boot Server
          |
    MySQL Database

## Kurulum Gereksinimleri

- JDK 25
- Maven
- MySQL Server 8
- Git
- MySQL Workbench (önerilen)

## Veritabanı Kurulumu

Temiz bir geliştirme veritabanı için database/schema
klasöründeki 001 ile 035 arasındaki SQL dosyalarını
numara sırasına göre çalıştırın.

Mevcut veritabanlarında yalnızca uygulanmamış
SQL değişikliklerini çalıştırın.

database/test-data klasöründeki veriler yalnızca
geliştirme ve test ortamları içindir.

Uygulama için gerekli MySQL kullanıcısını ve erişim
yetkilerini yerel ortamda yapılandırın.

## Ortam Değişkenleri

Veritabanı ve SMTP erişim bilgileri kaynak koda
yazılmamalıdır.

Gerekli ayarlar:

- DB_PASSWORD
- SPRING_DATASOURCE_PASSWORD
- SMTP_HOST
- SMTP_PORT
- SMTP_USERNAME
- SMTP_PASSWORD
- SMTP_FROM

Gerçek e-posta gönderimi için geçerli SMTP hesabı
yapılandırılmalıdır.

## Backend Çalıştırma

Proje ana klasöründe:

    mvn -f server/pom.xml spring-boot:run

Sunucu adresi:

    http://127.0.0.1:8080

## JavaFX Derleme

    mvn -f client/pom.xml clean compile

## Backend Testleri

    mvn -f server/pom.xml clean test

Testlerden önce yerel veritabanı bağlantısı ve
gerekli ortam değişkenleri hazırlanmalıdır.

## Güvenlik

- BCrypt ile şifre özetleme
- Token tabanlı oturum yönetimi
- Rol ve yetki bazlı erişim kontrolü
- Hatalı giriş sınırlaması
- E-posta doğrulama kodları
- Yönetici OTP doğrulaması
- Yönetici işlem kayıtları
- Kullanıcı engelleme ve içerik moderasyonu

## Finansal İşlemler

Sanal cüzdan ve ödeme işlemleri eğitim amaçlıdır.
Gerçek banka veya ödeme kuruluşu entegrasyonu yoktur.

## Sürüm Durumu

Backend modülleri geliştirilmiştir.
Ortak backend testleri başarılıdır.
Berra'nın öğrenci ekran kontrolleri tamamlanmıştır.

Ortak JavaFX entegrasyonu, yönetici ekran testleri,
uçtan uca işlem testleri ve gerçek SMTP teslimatı
son doğrulama aşamasındadır.

## Geliştirme Ekibi

- Berra
- Melike

## Geliştirme Süreci

Proje modüler geliştirme yaklaşımıyla hazırlanmıştır.

GitHub üzerinde feature branch, develop branch,
commit, pull request ve merge süreçleri kullanılmıştır.

## Proje Türü

Üniversite kapsamında geliştirilen eğitim amaçlı
masaüstü yazılım projesidir.
## Demo Hesapları

Uygulamanın incelenebilmesi için iki adet demo öğrenci hesabı hazırlanmıştır.

| Kullanıcı Adı | Şifre |
|---|---|
| demo_alici | Demo1234! |
| demo_satici | Demo5678! |

Her iki hesapta da başlangıçta 2000 TL sanal bakiye bulunmaktadır.

### Demo Kurulumu

- Veritabanı kurulumunu tamamlayınız.
- database/test-data/demo_hesaplar.sql dosyasını çalıştırınız.
- Sunucuyu ve masaüstü uygulamasını başlatınız.
- Yukarıdaki hesaplarla giriş yapınız.

Demo hesapları yalnızca yerel test ortamında kullanılmalıdır.
