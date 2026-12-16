USE YKS_KoclukDB;
SELECT (SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped=0) AS Tablo,
       (SELECT COUNT(*) FROM sys.foreign_keys WHERE is_disabled=0 AND is_not_trusted=0) AS GuvenilirFK,
       (SELECT COUNT(*) FROM sys.triggers WHERE parent_class=1 AND is_disabled=0) AS EtkinTetikleyici;
SELECT t.name AS Tablo, SUM(p.rows) AS Kayit
FROM sys.tables t JOIN sys.partitions p ON p.object_id=t.object_id
WHERE p.index_id IN (0,1) GROUP BY t.name ORDER BY t.name;

SELECT SUM(p.rows) AS ToplamKayit
FROM sys.tables t JOIN sys.partitions p ON p.object_id=t.object_id
WHERE t.is_ms_shipped=0 AND p.index_id IN (0,1);

SELECT u.Ad, u.Soyad, d.DenemeAdi, d.SinavTarihi,
       CAST(SUM(s.DogruSayisi-s.YanlisSayisi/4.0) AS DECIMAL(15,2)) AS Net
FROM dbo.Denemeler d
JOIN dbo.DenemeSonuclari s ON s.DenemeID=d.DenemeID
JOIN dbo.Ogrenciler o ON o.OgrenciID=d.OgrenciID
JOIN dbo.Kullanicilar u ON u.KullaniciID=o.KullaniciID
GROUP BY d.DenemeID, u.Ad, u.Soyad, d.DenemeAdi, d.SinavTarihi
ORDER BY d.SinavTarihi;

-- Haftalık program dışında kalan görevlerin kontrolü
SELECT COUNT(*) AS PlanDisiGorevSayisi
FROM dbo.Gorevler g
JOIN dbo.CalismaProgramlari p
    ON g.ProgramID = p.ProgramID
WHERE g.GorevTarihi NOT BETWEEN
    p.BaslangicTarihi AND p.BitisTarihi;

-- Deneme sonuçlarının kontrolü
SELECT COUNT(*) AS HataliSonucSayisi
FROM dbo.DenemeSonuclari s
JOIN dbo.Dersler d ON s.DersID = d.DersID
JOIN dbo.Denemeler dn ON s.DenemeID = dn.DenemeID
WHERE s.DogruSayisi + s.YanlisSayisi + s.BosSayisi
    <> d.SoruSayisi
    OR dn.DenemeTuru <> d.SinavTuru;


SELECT name,is_unique,is_disabled FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.Bildirimler');
IF OBJECT_ID(N'dbo.Bildirimler',N'U') IS NOT NULL
    SELECT COUNT(*) AS BildirimSayisi FROM dbo.Bildirimler;
ELSE PRINT N'Bildirimler için 05_bildirimler.sql bekleniyor.';
GO
