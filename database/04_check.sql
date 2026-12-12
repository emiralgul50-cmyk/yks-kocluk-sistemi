USE YKS_KoclukDB;
SELECT (SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped=0) AS Tablo,
       (SELECT COUNT(*) FROM sys.foreign_keys WHERE is_disabled=0 AND is_not_trusted=0) AS GuvenilirFK,
       (SELECT COUNT(*) FROM sys.triggers WHERE parent_class=1 AND is_disabled=0) AS EtkinTetikleyici;
SELECT t.name AS Tablo, SUM(p.rows) AS Kayit
FROM sys.tables t JOIN sys.partitions p ON p.object_id=t.object_id
WHERE p.index_id IN (0,1) GROUP BY t.name ORDER BY t.name;
EXEC dbo.AR2_VeriButunluguKontrol;
SELECT u.Ad, u.Soyad, d.DenemeAdi, d.SinavTarihi,
       CAST(SUM(s.DogruSayisi-s.YanlisSayisi/4.0) AS DECIMAL(7,2)) AS Net
FROM dbo.Denemeler d
JOIN dbo.DenemeSonuclari s ON s.DenemeID=d.DenemeID
JOIN dbo.Ogrenciler o ON o.OgrenciID=d.OgrenciID
JOIN dbo.Kullanicilar u ON u.KullaniciID=o.KullaniciID
GROUP BY d.DenemeID, u.Ad, u.Soyad, d.DenemeAdi, d.SinavTarihi
ORDER BY d.SinavTarihi;

