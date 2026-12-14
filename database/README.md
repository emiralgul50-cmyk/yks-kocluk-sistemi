# YKS Koçluk veritabanı

Her geliştirici kendi SQL Server örneğinde bir kez kurar. Mevcut YKS_KoclukDB varsa önce 04_check.sql ile inceleyin. Kurulum dosyaları mevcut veritabanını yükseltmez. Ara raporun demo veritabanları kullanılmaz.

## İlk kurulum

1. SSMS ile kendi SQL Server örneğinize bağlanın. Yeni sorgu penceresinde Sorgu > SQLCMD Modu seçeneğini açın. Her betiğin tamamını çalıştırın. Hata alırsanız sonraki dosyaya geçmeyin.
2. 01_schema.sql ile veritabanını ve 13 tabloyu oluşturun.
3. 02_triggers.sql ile 10 tetikleyiciyi ekleyin.
4. Örnek veri istiyorsanız database klasöründe Python 3 ile aşağıdaki komutları çalıştırın.

    python -m pip install bcrypt
    python prepare_sample.py

5. Üç yerel parolayı güvenli bir yere kaydedin. 03_sample_data.sql şablondur. SSMS SQLCMD modunda çalıştıracağınız dosya, üretilen 03_local.sql dosyasıdır. Bu dosyayı ve parolaları paylaşmayın. Yardımcı program mevcut dosyanın üzerine yazmaz.
6. 04_check.sql dosyasını çalıştırın. Bu sorgu salt okunurdur. 13 tablo, 16 güvenilir yabancı anahtar ve 10 etkin tetikleyici beklenir. PlanDisiGorevSayisi ve HataliSonucSayisi değerleri sıfır olmalıdır. Başlangıç verisinde toplam 32 kayıt bulunur. Ece'nin iki TYT neti 59,50 ve 68,50, AYT matematik neti 24,50 olur.

## Uygulama ile bağlantı

Ara Rapor 2 son sürümündeki şema temel alındı. GorusmeAktarim yalnızca TRUNCATE örneğiydi. HazirlikNotu doğrudan Gorusmeler içinde tanımlandı. Rehber için eklenen Dersler.SoruSayisi pozitif olmalıdır. İki tetikleyici, sonuç veya ders değiştiğinde doğru, yanlış ve boş toplamını da denetler.

Örnekler Kasım 2026 tarihlidir. Katalogda dört TYT testi ve AYT matematik bulunur. Hesaplar uygulama içindir. SQL Server oturumu için kullanılmaz. Spring Boot tarafında şemayı korumak için spring.jpa.hibernate.ddl-auto=validate kullanın.

Başlangıç verisini doğruladıktan sonra koç olarak **Ders ve Konu Kataloğu** ekranından **Eksik standart dersleri ekle** düğmesiyle SAY, EA ve SOZ için tüm AYT derslerini ekleyebilirsiniz. Bu işlem mevcut dersleri güncellemez ve yeni eklenen dersler toplam kayıt sayısını artırır.

## Mevcut kurulumda bildirim geçişi

1. Uygulamayı durdurun. SSMS içinde veritabanı > Görevler > Yedekle yoluyla yeni, korumalı bir dosyaya tam COPY_ONLY yedek alın. CHECKSUM ve bitince doğrulama seçeneklerini açın. Geri yüklemeyi ayrı bir ortamda sınayın.
2. Önce ayrı SQL Server test ortamında deneyin. Yeni kurulum betiklerinin kopyalarında yalnızca hedef adını YKS_KoclukDB_Test yapın. 01, 02 ve yalnızca boş teste 03 sırasıyla SQLCMD modunda uygulanır. Örnek hesaplar için test ortamına özgü değerler kullanın. Eski sürümden geçişi sınamak için önceki 01 şemasıyla da deneyin. 04 betiğindeki USE satırını hedefe uyarlayın.
3. Mevcut gerçek sistemde açık onaydan sonra yalnızca 05_bildirimler.sql çalıştırın. SSMS listesinden hedefi seçin, SELECT DB_NAME() ile kontrol edin. Dosya mevcut tabloları değiştirmeden Bildirimler, kullanıcı FK, hedef kontrolü, benzersiz olay anahtarı ve gelen kutusu indeksi ekler. 01–03 yeniden çalıştırılmaz.
4. SELECT name,is_disabled FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.Bildirimler'); ve SELECT COUNT(*) FROM dbo.Bildirimler; ile kontrol edin. İlk çalıştırmada tablo boş olmalıdır. İkinci uygulama mevcut kayıtları korumalıdır. 04 kontrol dosyası gerçek hedef adını içerir.
5. Hata sırasında işlem geri alınır. Başarılı geçiş sonrası sorun varsa uygulamanın önceki sürümüne dönün ve ek tabloyu koruyun. Geri yüklemeyi ayrı veritabanına yapın. Sonradan oluşan veriler incelenmeden asıl veritabanının üzerine yazmayın.
