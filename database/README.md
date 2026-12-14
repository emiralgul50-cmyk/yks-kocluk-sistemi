# YKS Koçluk veritabanı

Her geliştirici kendi SQL Server örneğinde bir kez kurar. Mevcut YKS_KoclukDB varsa önce 04_check.sql ile inceleyin. Kurulum dosyaları mevcut veritabanını yükseltmez. Ara raporun demo veritabanları kullanılmaz.

## İlk kurulum

1. SSMS ile kendi SQL Server örneğinize bağlanın. Yeni sorgu penceresinde Sorgu > SQLCMD Modu seçeneğini açın. Her betiğin tamamını çalıştırın. Hata alırsanız sonraki dosyaya geçmeyin.
2. 01_schema.sql ile veritabanını ve 12 tabloyu oluşturun.
3. 02_triggers.sql ile 10 tetikleyiciyi ekleyin.
4. Örnek veri istiyorsanız database klasöründe Python 3 ile aşağıdaki komutları çalıştırın.

    python -m pip install bcrypt
    python prepare_sample.py

5. Üç yerel parolayı güvenli bir yere kaydedin. 03_sample_data.sql şablondur. SSMS SQLCMD modunda çalıştıracağınız dosya, üretilen 03_local.sql dosyasıdır. Bu dosyayı ve parolaları paylaşmayın. Yardımcı program mevcut dosyanın üzerine yazmaz.
6. 04_check.sql dosyasını çalıştırın. Bu sorgu salt okunurdur. 12 tablo, 15 güvenilir yabancı anahtar ve 10 etkin tetikleyici beklenir. PlanDisiGorevSayisi ve HataliSonucSayisi değerleri sıfır olmalıdır. Başlangıç verisinde toplam 32 kayıt bulunur. Ece'nin iki TYT neti 59,50 ve 68,50, AYT matematik neti 24,50 olur.

## Uygulama ile bağlantı

Ara Rapor 2 son sürümündeki şema temel alındı. GorusmeAktarim yalnızca TRUNCATE örneğiydi. HazirlikNotu doğrudan Gorusmeler içinde tanımlandı. Rehber için eklenen Dersler.SoruSayisi pozitif olmalıdır. İki tetikleyici, sonuç veya ders değiştiğinde doğru, yanlış ve boş toplamını da denetler.

Örnekler Kasım 2026 tarihlidir. Katalogda dört TYT testi ve AYT matematik bulunur. Hesaplar uygulama içindir. SQL Server oturumu için kullanılmaz. Spring Boot tarafında şemayı korumak için spring.jpa.hibernate.ddl-auto=none kullanın.

Başlangıç verisini doğruladıktan sonra koç olarak **Ders ve Konu Kataloğu** ekranından **Eksik standart dersleri ekle** düğmesiyle SAY, EA ve SOZ için tüm AYT derslerini ekleyebilirsiniz. Bu işlem mevcut dersleri güncellemez ve yeni eklenen dersler toplam kayıt sayısını artırır.
