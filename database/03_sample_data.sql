:on error exit
USE YKS_KoclukDB;
GO
SET XACT_ABORT ON;
BEGIN TRANSACTION;

-- Önce yerel BCrypt değerlerini oluşturun (README.md).
IF EXISTS (SELECT 1 FROM dbo.Kullanicilar)
    THROW 51001, N'Örnek kayıtlar sadece boş kuruluma eklenebilir.', 1;
IF (SELECT COUNT(*) FROM sys.triggers WHERE parent_class=1 AND is_disabled=0) <> 10
    THROW 51002, N'Önce tetikleyicileri kurun.', 1;

INSERT dbo.Kullanicilar (Ad, Soyad, Email, SifreHash, Rol)
VALUES (N'Ada',N'Yalın','ada@example.invalid','__ADA__','Koc'),
       (N'Ece',N'Gün','ece@example.invalid','__ECE__','Ogrenci'),
       (N'Can',N'Koru','can@example.invalid','__CAN__','Ogrenci');
IF EXISTS (SELECT 1 FROM dbo.Kullanicilar WHERE LEN(SifreHash)<>60 OR SifreHash NOT LIKE '$2%')
    THROW 51003, N'Yerel BCrypt değerleri gerekiyor.', 1;

INSERT dbo.Okullar (OkulAdi, Il, Ilce, OkulTuru)
VALUES (N'Örnek Ufuk Anadolu Lisesi',N'İstanbul',N'Kadıköy',
        N'Anadolu Lisesi');

INSERT dbo.Koclar (KullaniciID, UzmanlikAlani, DeneyimYili)
SELECT KullaniciID, N'YKS çalışma planlaması', 5
FROM dbo.Kullanicilar WHERE Email='ada@example.invalid';

INSERT dbo.Ogrenciler (KullaniciID, KocID, OkulID, DogumTarihi,
    Sinif, PuanTuru, HedefUniversite, HedefBolum, HedefSiralama)
SELECT u.KullaniciID, k.KocID, o.OkulID, v.dogum, N'12',
       v.puan, v.uni, v.bolum, v.sira
FROM (VALUES
 ('ece@example.invalid','20081012','SAY',N'İTÜ',N'Bilgisayar',3500),
 ('can@example.invalid','20080521','EA',N'Marmara',N'Hukuk',6000)
) v(email,dogum,puan,uni,bolum,sira)
JOIN dbo.Kullanicilar u ON u.Email=v.email
JOIN dbo.Kullanicilar a ON a.Email='ada@example.invalid'
JOIN dbo.Koclar k ON k.KullaniciID=a.KullaniciID
JOIN dbo.Okullar o ON o.Il=N'İstanbul' AND o.Ilce=N'Kadıköy'
 AND o.OkulAdi=N'Örnek Ufuk Anadolu Lisesi';

INSERT dbo.Dersler (DersAdi, SinavTuru, SoruSayisi)
VALUES (N'Türkçe','TYT',40), (N'Temel Matematik','TYT',40),
       (N'Sosyal Bilimler','TYT',20), (N'Fen Bilimleri','TYT',20),
       (N'Matematik','AYT',40);

INSERT dbo.Konular (DersID, KonuAdi)
SELECT d.DersID, v.konu FROM (VALUES
    (N'Türkçe',N'Paragraf'), (N'Temel Matematik',N'Problemler')
) v(ders,konu) JOIN dbo.Dersler d
  ON d.DersAdi=v.ders AND d.SinavTuru='TYT';

DECLARE @Ece INT = (
    SELECT o.OgrenciID FROM dbo.Ogrenciler o JOIN dbo.Kullanicilar u
      ON u.KullaniciID=o.KullaniciID WHERE u.Email='ece@example.invalid');
INSERT dbo.Gorusmeler (OgrenciID, KocID, GorusmeTuru,
    BaslangicZamani, BitisZamani, ZoomLink, Durum)
SELECT @Ece, o.KocID, v.tur, v.bas, v.bit, v.url, v.durum
FROM dbo.Ogrenciler o CROSS JOIN (VALUES
 ('Sesli','2026-11-23T15:00:00','2026-11-23T15:30:00',NULL,'Tamamlandi'),
 ('Goruntulu','2026-11-24T15:00:00','2026-11-24T15:40:00',
  'https://gorusme.example.invalid/ece','Planlandi')
) v(tur,bas,bit,url,durum) WHERE o.OgrenciID=@Ece;

INSERT dbo.Mesajlar (GonderenID, AliciID, MesajIcerigi)
SELECT k.KullaniciID, o.KullaniciID, N'Görüşmede yanlış sorulara bakalım.'
FROM dbo.Ogrenciler o JOIN dbo.Koclar k ON k.KocID=o.KocID
WHERE o.OgrenciID=@Ece;

INSERT dbo.CalismaProgramlari (OgrenciID, ProgramAdi, BaslangicTarihi,
    BitisTarihi, Aciklama)
VALUES (@Ece,N'Kasım son hafta','20261123','20261129',
        N'Paragrafta süre, problemlerde doğruluk');

DECLARE @Plan INT = (SELECT ProgramID FROM dbo.CalismaProgramlari
    WHERE OgrenciID=@Ece AND BaslangicTarihi='20261123');
INSERT dbo.Gorevler (ProgramID, KonuID, GorevAdi, GorevTarihi,
    HedefSoruSayisi, HedefSureDakika)
SELECT @Plan, k.KonuID, v.ad, v.gun, v.soru, v.dk
FROM (VALUES
 (N'Türkçe',N'Paragraf',N'Paragraf çalışması','20261123',25,30),
 (N'Temel Matematik',N'Problemler',N'Problem çalışması','20261124',20,40)
) v(ders,konu,ad,gun,soru,dk)
JOIN dbo.Dersler d ON d.DersAdi=v.ders AND d.SinavTuru='TYT'
JOIN dbo.Konular k ON k.DersID=d.DersID AND k.KonuAdi=v.konu;

INSERT dbo.Denemeler (OgrenciID, DenemeAdi, DenemeTuru, YayinAdi, SinavTarihi)
VALUES (@Ece,N'TYT Başlangıç','TYT',N'Örnek Yayın','20261108'),
       (@Ece,N'AYT Matematik','AYT',N'Örnek Yayın','20261115'),
       (@Ece,N'TYT İzleme','TYT',N'Örnek Yayın','20261122');

INSERT dbo.DenemeSonuclari (DenemeID, DersID, DogruSayisi, YanlisSayisi, BosSayisi)
SELECT d.DenemeID, r.DersID, v.dogru, v.yanlis, v.bos
FROM (VALUES
 (N'TYT Başlangıç',N'Türkçe',22,9,9),
 (N'TYT Başlangıç',N'Sosyal Bilimler',11,4,5),
 (N'TYT Başlangıç',N'Temel Matematik',21,10,9),
 (N'TYT Başlangıç',N'Fen Bilimleri',13,7,0),
 (N'TYT İzleme',N'Türkçe',25,7,8),
 (N'TYT İzleme',N'Sosyal Bilimler',13,4,3),
 (N'TYT İzleme',N'Temel Matematik',22,10,8),
 (N'TYT İzleme',N'Fen Bilimleri',15,5,0),
 (N'AYT Matematik',N'Matematik',26,6,8)
) v(deneme,ders,dogru,yanlis,bos)
JOIN dbo.Denemeler d ON d.DenemeAdi=v.deneme AND d.OgrenciID=@Ece
JOIN dbo.Dersler r ON r.DersAdi=v.ders AND r.SinavTuru=d.DenemeTuru;

UPDATE dbo.Gorevler SET TamamlandiMi=1, TamamlanmaZamani='2026-11-23T18:30:00'
WHERE ProgramID=@Plan AND GorevAdi=N'Paragraf çalışması';

COMMIT;
GO
EXEC dbo.AR2_VeriButunluguKontrol;
GO
