USE YKS_KoclukDB;
GO
-- 1. En az iki öğrencisi olan koçların öğrenci sayıları
SELECT k.KocID, u.Ad, u.Soyad, COUNT(*) AS OgrenciSayisi
FROM dbo.Koclar k
JOIN dbo.Kullanicilar u ON u.KullaniciID = k.KullaniciID
JOIN dbo.Ogrenciler o ON o.KocID = k.KocID
GROUP BY k.KocID, u.Ad, u.Soyad
HAVING COUNT(*) >= 2
ORDER BY OgrenciSayisi DESC, k.KocID;

-- 2. En az iki konusu bulunan derslerin kapsamı
SELECT d.SinavTuru, d.DersAdi, COUNT(*) AS KonuSayisi
FROM dbo.Dersler d
JOIN dbo.Konular k ON k.DersID = d.DersID
GROUP BY d.DersID, d.SinavTuru, d.DersAdi
HAVING COUNT(*) >= 2
ORDER BY KonuSayisi DESC, d.SinavTuru, d.DersAdi;

-- 3. Tamamlanmamış görevleri olan programların iş yükü
SELECT p.ProgramID, p.OgrenciID, COUNT(*) AS ToplamGorev,
       SUM(CASE WHEN g.TamamlandiMi = 0 THEN 1 ELSE 0 END) AS KalanGorev
FROM dbo.CalismaProgramlari p
JOIN dbo.Gorevler g ON g.ProgramID = p.ProgramID
GROUP BY p.ProgramID, p.OgrenciID
HAVING SUM(CASE WHEN g.TamamlandiMi = 0 THEN 1 ELSE 0 END) > 0
ORDER BY KalanGorev DESC, p.ProgramID;

-- 4. En az iki görüşme kaydı bulunan öğrenciler (tüm durumlar)
SELECT o.OgrenciID, u.Ad, u.Soyad, COUNT(*) AS GorusmeSayisi
FROM dbo.Ogrenciler o
JOIN dbo.Kullanicilar u ON u.KullaniciID = o.KullaniciID
JOIN dbo.Gorusmeler g ON g.OgrenciID = o.OgrenciID
GROUP BY o.OgrenciID, u.Ad, u.Soyad
HAVING COUNT(*) >= 2
ORDER BY GorusmeSayisi DESC, o.OgrenciID;

-- 5. Aynı türde en az iki sonuçlu denemesi olan öğrencilerin ortalama neti
WITH Netler AS (
    SELECT d.OgrenciID, d.DenemeTuru, d.DenemeID,
           SUM(s.DogruSayisi - s.YanlisSayisi / 4.0) AS Net
    FROM dbo.Denemeler d
    JOIN dbo.DenemeSonuclari s ON s.DenemeID = d.DenemeID
    GROUP BY d.OgrenciID, d.DenemeTuru, d.DenemeID
)
SELECT n.OgrenciID, u.Ad, u.Soyad, n.DenemeTuru, COUNT(*) AS DenemeSayisi,
       CAST(AVG(n.Net) AS DECIMAL(15,2)) AS OrtalamaNet
FROM Netler n
JOIN dbo.Ogrenciler o ON o.OgrenciID = n.OgrenciID
JOIN dbo.Kullanicilar u ON u.KullaniciID = o.KullaniciID
GROUP BY n.OgrenciID, u.Ad, u.Soyad, n.DenemeTuru
HAVING COUNT(*) >= 2
ORDER BY n.DenemeTuru, OrtalamaNet DESC, n.OgrenciID;
