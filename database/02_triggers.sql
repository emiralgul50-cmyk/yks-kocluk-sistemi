:on error exit
USE YKS_KoclukDB;
GO
SET XACT_ABORT ON;
BEGIN TRANSACTION;
GO
CREATE TRIGGER dbo.TR_Kullanicilar_Kural
ON dbo.Kullanicilar AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
IF EXISTS (
    SELECT 1 FROM inserted i
    WHERE (i.Rol <> 'Koc' AND EXISTS
       (SELECT 1 FROM dbo.Koclar k WHERE k.KullaniciID=i.KullaniciID))
       OR (i.Rol <> 'Ogrenci' AND EXISTS
       (SELECT 1 FROM dbo.Ogrenciler o WHERE o.KullaniciID=i.KullaniciID)))
    THROW 51101, N'Rol mevcut profille çelişiyor.', 1;
END;
GO

CREATE TRIGGER dbo.TR_Koclar_Kural
ON dbo.Koclar AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
IF EXISTS (
    SELECT 1 FROM inserted i
    JOIN dbo.Kullanicilar u ON u.KullaniciID=i.KullaniciID
    LEFT JOIN deleted d ON d.KocID=i.KocID
    WHERE u.Rol <> 'Koc' OR d.KullaniciID <> i.KullaniciID)
    THROW 51102, N'Profil hesabı veya rolü geçersiz.', 1;
END;
GO

CREATE TRIGGER dbo.TR_Ogrenciler_Kural
ON dbo.Ogrenciler AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
IF EXISTS (
    SELECT 1 FROM inserted i
    JOIN dbo.Kullanicilar u ON u.KullaniciID=i.KullaniciID
    LEFT JOIN deleted d ON d.OgrenciID=i.OgrenciID
    WHERE u.Rol <> 'Ogrenci' OR d.KullaniciID <> i.KullaniciID)
    THROW 51102, N'Profil hesabı veya rolü geçersiz.', 1;
IF EXISTS (
    SELECT 1 FROM inserted i JOIN dbo.Gorusmeler g
      ON g.OgrenciID=i.OgrenciID
    WHERE g.Durum='Planlandi' AND g.KocID <> i.KocID)
    THROW 51103, N'Önce eski koçun randevusunu kapatın.', 1;
END;
GO

CREATE TRIGGER dbo.TR_Gorusmeler_Kural
ON dbo.Gorusmeler AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
IF EXISTS (
    SELECT 1 FROM inserted i
    JOIN dbo.Ogrenciler o ON o.OgrenciID=i.OgrenciID
    LEFT JOIN deleted d ON d.GorusmeID=i.GorusmeID
    WHERE i.KocID <> o.KocID AND (d.GorusmeID IS NULL
      OR i.Durum='Planlandi' OR i.KocID <> d.KocID
      OR i.OgrenciID <> d.OgrenciID))
    THROW 51104, N'Görüşme güncel koça ait olmalı.', 1;
END;
GO

CREATE TRIGGER dbo.TR_Mesajlar_Kural
ON dbo.Mesajlar AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
IF EXISTS (
    SELECT 1 FROM inserted i
    LEFT JOIN deleted d ON d.MesajID=i.MesajID
    WHERE (d.MesajID IS NULL OR d.GonderenID <> i.GonderenID
        OR d.AliciID <> i.AliciID)
      AND NOT EXISTS (
        SELECT 1 FROM dbo.Ogrenciler o
        JOIN dbo.Koclar k ON k.KocID=o.KocID
        WHERE (o.KullaniciID=i.GonderenID AND k.KullaniciID=i.AliciID)
           OR (k.KullaniciID=i.GonderenID AND o.KullaniciID=i.AliciID)))
    THROW 51105, N'Mesaj tarafları güncel koç ve öğrenci olmalı.', 1;
END;
GO

CREATE TRIGGER dbo.TR_Gorevler_Kural
ON dbo.Gorevler AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
IF EXISTS (
    SELECT 1 FROM inserted g
    JOIN dbo.CalismaProgramlari p ON p.ProgramID=g.ProgramID
    WHERE g.GorevTarihi NOT BETWEEN p.BaslangicTarihi AND p.BitisTarihi)
    THROW 51106, N'Görev haftalık planın dışında.', 1;
END;
GO

CREATE TRIGGER dbo.TR_CalismaProgramlari_Kural
ON dbo.CalismaProgramlari AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
IF EXISTS (
    SELECT 1 FROM dbo.Gorevler g
    JOIN inserted p ON p.ProgramID=g.ProgramID
    WHERE g.GorevTarihi NOT BETWEEN p.BaslangicTarihi AND p.BitisTarihi)
    THROW 51106, N'Görev haftalık planın dışında.', 1;
END;
GO

CREATE TRIGGER dbo.TR_DenemeSonuclari_Kural
ON dbo.DenemeSonuclari AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
IF EXISTS (
    SELECT 1 FROM inserted s
    JOIN dbo.Denemeler d ON d.DenemeID=s.DenemeID
    JOIN dbo.Dersler r ON r.DersID=s.DersID
    WHERE d.DenemeTuru <> r.SinavTuru)
    THROW 51107, N'Ders ve deneme oturumları uyuşmuyor.', 1;
IF EXISTS (
    SELECT 1 FROM inserted s
    JOIN dbo.Dersler r ON r.DersID=s.DersID
    WHERE CAST(s.DogruSayisi AS BIGINT)+s.YanlisSayisi+s.BosSayisi <> r.SoruSayisi)
    THROW 51108, N'Doğru, yanlış ve boş toplamı dersin soru sayısına eşit olmalı.', 1;
END;
GO

CREATE TRIGGER dbo.TR_Denemeler_Kural
ON dbo.Denemeler AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
IF EXISTS (
    SELECT 1 FROM dbo.DenemeSonuclari s
    JOIN inserted d ON d.DenemeID=s.DenemeID
    JOIN dbo.Dersler r ON r.DersID=s.DersID
    WHERE d.DenemeTuru <> r.SinavTuru)
    THROW 51107, N'Ders ve deneme oturumları uyuşmuyor.', 1;
END;
GO

CREATE TRIGGER dbo.TR_Dersler_Kural
ON dbo.Dersler AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
IF EXISTS (
    SELECT 1 FROM dbo.DenemeSonuclari s
    JOIN dbo.Denemeler d ON d.DenemeID=s.DenemeID
    JOIN inserted r ON r.DersID=s.DersID
    WHERE d.DenemeTuru <> r.SinavTuru)
    THROW 51107, N'Ders ve deneme oturumları uyuşmuyor.', 1;
IF EXISTS (
    SELECT 1 FROM dbo.DenemeSonuclari s
    JOIN inserted r ON r.DersID=s.DersID
    WHERE CAST(s.DogruSayisi AS BIGINT)+s.YanlisSayisi+s.BosSayisi <> r.SoruSayisi)
    THROW 51108, N'Doğru, yanlış ve boş toplamı dersin soru sayısına eşit olmalı.', 1;
END;
GO

CREATE PROCEDURE dbo.AR2_VeriButunluguKontrol
AS
BEGIN
    SET NOCOUNT ON;
    SELECT N'Profili eksik veya rolü yanlış hesap' AS Kontrol, COUNT(*) AS HataSayisi
    FROM dbo.Kullanicilar u
    LEFT JOIN dbo.Koclar k ON k.KullaniciID=u.KullaniciID
    LEFT JOIN dbo.Ogrenciler o ON o.KullaniciID=u.KullaniciID
    WHERE (u.Rol='Koc' AND (k.KocID IS NULL OR o.OgrenciID IS NOT NULL))
       OR (u.Rol='Ogrenci' AND (o.OgrenciID IS NULL OR k.KocID IS NOT NULL))
    UNION ALL
    SELECT N'Planlı görüşmede farklı koç', COUNT(*)
    FROM dbo.Gorusmeler g JOIN dbo.Ogrenciler o ON o.OgrenciID=g.OgrenciID
    WHERE g.Durum='Planlandi' AND g.KocID<>o.KocID
    UNION ALL
    SELECT N'Çakışan planlı görüşme çifti', COUNT(*)
    FROM dbo.Gorusmeler a JOIN dbo.Gorusmeler b ON a.GorusmeID<b.GorusmeID
    WHERE a.Durum='Planlandi' AND b.Durum='Planlandi'
      AND (a.KocID=b.KocID OR a.OgrenciID=b.OgrenciID)
      AND a.BaslangicZamani<b.BitisZamani AND b.BaslangicZamani<a.BitisZamani
    UNION ALL
    SELECT N'Plan dışı görev', COUNT(*)
    FROM dbo.Gorevler g JOIN dbo.CalismaProgramlari p ON p.ProgramID=g.ProgramID
    WHERE g.GorevTarihi NOT BETWEEN p.BaslangicTarihi AND p.BitisTarihi
    UNION ALL
    SELECT N'Aynı roldeki kullanıcılar arasında mesaj', COUNT(*)
    FROM dbo.Mesajlar m JOIN dbo.Kullanicilar a ON a.KullaniciID=m.GonderenID
    JOIN dbo.Kullanicilar b ON b.KullaniciID=m.AliciID WHERE a.Rol=b.Rol
    UNION ALL
    SELECT N'Hatalı oturum veya soru toplamı', COUNT(*)
    FROM dbo.DenemeSonuclari s JOIN dbo.Denemeler d ON d.DenemeID=s.DenemeID
    JOIN dbo.Dersler r ON r.DersID=s.DersID
    WHERE d.DenemeTuru<>r.SinavTuru
       OR CAST(s.DogruSayisi AS BIGINT)+s.YanlisSayisi+s.BosSayisi<>r.SoruSayisi;
END;
GO
COMMIT;
GO
