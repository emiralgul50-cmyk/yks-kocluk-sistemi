# Kerem ve Ömer için güncelleme rehberi

## Develop dalını güncelleyin

PR birleştirildikten sonra yerel değişiklikleri gözden geçirin. Açık çalışmanızı kendi dalında commit edin veya `git stash push -u -m "Güncelleme öncesi yerel çalışma"` ile geçici olarak saklayın. Ardından şu komutları sırayla çalıştırın.

```powershell
git status -sb
git fetch origin
git switch develop
git pull --ff-only origin develop
git status -sb
git log -1 --oneline
```

Fast-forward işlemi reddedilirse yerel commitleri inceleyin. Sakladığınız değişikliklere kendi çalışma dalınızda dönün.

## Mevcut SQL Server veritabanını güncelleyin

1. Uygulamayı durdurun. SSMS ile kendi SQL Server örneğinize bağlanın. Yeni bir dosyaya tam COPY_ONLY yedek alın, CHECKSUM kullanın ve RESTORE VERIFYONLY WITH CHECKSUM ile doğrulayın.
2. `YKS_KoclukDB` hedefini seçin ve `SELECT DB_NAME()` ile doğrulayın. [04_check.sql](../database/04_check.sql) dosyasını ve aşağıdaki sorguları inceleyin.

```sql
SELECT COL_LENGTH('dbo.Dersler','SoruSayisi') AS SoruSayisiBoyutu;
SELECT OBJECT_DEFINITION(OBJECT_ID('dbo.CK_Gorusmeler_Durum')) AS GorusmeDurumlari;
SELECT t.name AS Tablo, i.name AS Indeks, c.name AS Kolon, ic.key_ordinal
FROM sys.indexes i
JOIN sys.tables t ON t.object_id=i.object_id
JOIN sys.index_columns ic ON ic.object_id=i.object_id AND ic.index_id=i.index_id
JOIN sys.columns c ON c.object_id=ic.object_id AND c.column_id=ic.column_id
WHERE t.name IN ('Denemeler','DenemeSonuclari','Dersler','Konular')
  AND i.is_unique=1 AND ic.key_ordinal>0
ORDER BY t.name,i.name,ic.key_ordinal;
SELECT name,is_disabled FROM sys.triggers WHERE parent_class=1 ORDER BY name;
```

3. `Dersler.SoruSayisi` pozitif olmalı. Deneme sonuçlarında `DenemeID, DersID` benzersizliği, ders ve konu benzersizlikleri ve 10 etkin tetikleyici beklenir. `Denemeler` başlık tekrarı öğrenci, tür, tarih, ad ve yayınevine göre servis tarafından kontrol edilir. Görüşme durumları `Planlandi`, `Tamamlandi` ve `Iptal` olmalıdır. Şemanızı [01_schema.sql](../database/01_schema.sql) ile karşılaştırın. Eksik eski düzenlemeler için ekiple şemanıza uygun, veri koruyan bir betik belirleyin.
4. Ön koşullar uyumluysa mevcut veritabanında [05_bildirimler.sql](../database/05_bildirimler.sql) çalıştırın. Mevcut sistemde 01, 02 ve 03 kurulum betiklerini yeniden çalıştırmayın.
5. 04 kontrolünü tekrarlayın. 13 uygulama tablosu, 16 güvenilir FK ve 10 etkin tetikleyici beklenir. `sysdiagrams` varsa toplam tablo sayısı 14 olabilir. Bildirim tablosunda `IX_Bildirim_Gelen` ve `UQ_Bildirim_Olay` etkin olmalı.

Yeni ve boş kurulum için [veritabanı kurulum rehberini](../database/README.md) izleyin.

## Java ve yerel bağlantı

Java 21'i terminal ve IntelliJ proje SDK'sında seçin. `application-local.properties.example` dosyasını aynı dizinde `application-local.properties` adıyla yerel olarak kopyalayın. Kendi SQL Server adresinizi ve hesabınızı girin. Parolayı IDE çalıştırma yapılandırmanızda veya güvenli ortam ayarınızda `YKS_DB_PASSWORD` olarak verin. IntelliJ'de yerel çalıştırmada `SPRING_PROFILES_ACTIVE=local` ayarlanabilir. Uygulama ayrıca yerel dosyayı isteğe bağlı olarak içe aktarır.

PowerShell'de `.\mvnw.cmd test` çalıştırın. Tam SQL Server paketi için ayrı `YKS_KoclukDB_Test` ve yalnız test veritabanına erişen hesabı kullanın. `YKS_TEST_SQL=true`, `YKS_TEST_USER` ve `YKS_TEST_PASSWORD` test oturumunda tanımlanır. IntelliJ'de Java 21 ile `YksKoclukApplication` sınıfını başlatın.

## Katalog ve kabul kontrolü

Yerel katalog verileri Git ile taşınmaz. Koç olarak Ders ve Konu Kataloğu'nda gerekirse önce **Eksik standart dersleri ekle**, ardından **Eksik Standart Konuları Ekle** düğmesini kullanın. Mevcut konular korunur ve tekrar çalıştırma aynı konuları çoğaltmaz.

- [ ] Koç ve öğrenci girişi ile ana paneller
- [ ] Bildirim tablosu ve bildirim paneli
- [ ] Görüşme takvimi ve haftalık çalışma programı
- [ ] Öğrenci deneme kaydı ve katalog filtreleri
- [ ] Mesajlaşma ve okunma durumu
