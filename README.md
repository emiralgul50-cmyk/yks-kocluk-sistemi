# YKS Koçluk ve Öğrenci Takip Sistemi

BLM3001 – Veritabanı Yönetim Sistemleri dersi kapsamında
geliştirilen web tabanlı öğrenci takip sistemidir.

Projenin amacı, YKS öğrencilerinin çalışma süreçlerini,
deneme sonuçlarını ve koçlarıyla olan iletişimlerini
tek bir platform üzerinden yönetebilmektir.

## Kullanılan Teknolojiler

- Java 21
- Spring Boot 4.2.0
- Maven
- Spring Data JPA
- Spring Security
- Thymeleaf
- Microsoft SQL Server
- HTML, CSS, JavaScript ve Bootstrap (planlanan arayüz)

## Grup Üyeleri ve Görev Dağılımı

| Öğrenci | Öğrenci No | Sorumluluk |
|---|---|---|
| Kerem Kaynar | 171424005 | Proje altyapısı, kullanıcı yönetimi, giriş sistemi ve öğrenci takibi |
| Muhammet Emir Algül | 170424013 | Görüşmeler, mesajlaşma, çalışma programları ve görevler |
| Ömer Avcu | 171424012 | Deneme sınavları, dersler, konular ve performans analizleri |

## Proje Kurulumu

### 1. Gereksinimler

- JDK 21
- IntelliJ IDEA
- Microsoft SQL Server Express
- SQL Server Management Studio
- Git
- Python 3 (örnek verilerin hazırlanması için)

### 2. Veritabanı kurulumu

SQL Server üzerinde TCP/IP protokolünü etkinleştirin.
Yerel bağlantı için 127.0.0.1 adresini ve 1433 portunu kullanın.

SQL Server Authentication desteği için Mixed Mode etkin olmalıdır.

database klasöründeki README.md dosyasında belirtilen
kurulum adımlarını sırasıyla uygulayın.

Veritabanı adı: YKS_KoclukDB

Veritabanı yapısı:

- 12 tablo
- 15 Foreign Key
- 10 Trigger

SQL Server üzerinde yks_app isimli bir kullanıcı oluşturun.

YKS_KoclukDB veritabanında aşağıdaki rolleri verin.

- db_datareader
- db_datawriter

### 3. Uygulama bağlantı ayarları

src/main/resources klasöründeki

application-local.properties.example

dosyasını kopyalayarak aşağıdaki isimle kaydedin.

application-local.properties

IntelliJ IDEA içerisinde Run > Edit Configurations
bölümünden aşağıdaki ortam değişkenini tanımlayın.

YKS_DB_PASSWORD

Değer olarak kendi yks_app kullanıcınızın
veritabanı parolasını girin.

Kişisel şifrelerinizi GitHub'a göndermeyin.

### 4. Uygulamayı çalıştırma

Projeyi IntelliJ IDEA üzerinden açın.
Maven bağımlılıklarının yüklenmesini bekleyin.

YksKoclukApplication.java sınıfını çalıştırın.

Tarayıcı üzerinden aşağıdaki adrese gidin.

http://localhost:8080

## Proje Paket Yapısı

```text
com.ykskocluk
├── config
├── security
├── user
├── student
├── dashboard
├── meeting
├── message
├── studyplan
├── task
├── exam
├── analysis
└── catalog
```

## GitHub Çalışma Düzeni

| Branch | Kullanım amacı |
|---|---|
| main | Çalışan ve kararlı sürüm |
| develop | Ortak geliştirme dalı |
| feature/kerem | Kerem'in geliştirmeleri |
| feature/emir | Emir'in geliştirmeleri |
| feature/omer | Ömer'in geliştirmeleri |

Her grup üyesi kendi branch'i üzerinde çalışır.
Tamamlanan geliştirmeler Pull Request aracılığıyla
develop dalına birleştirilir.

Ortak yapılandırma dosyalarında değişiklik yapılmadan
önce ekip üyeleri bilgilendirilir.

## Mevcut Durum

- Veritabanı kurulumu tamamlandı.
- Spring Boot proje altyapısı oluşturuldu.
- SQL Server bağlantısı sağlandı.
- Ortak paket ve klasör yapısı hazırlandı.
- Spring Security varsayılan giriş ekranı çalışıyor.
- Uygulama modüllerinin geliştirilmesi devam ediyor.