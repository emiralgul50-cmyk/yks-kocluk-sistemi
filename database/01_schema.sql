:on error exit
-- SSMS > Sorgu > SQLCMD Modu. Yalnızca yeni kurulum.
USE master;
GO
IF DB_ID(N'YKS_KoclukDB') IS NOT NULL
    THROW 51000, N'Veritabanı zaten var. Kurulum durduruldu.', 1;
CREATE DATABASE YKS_KoclukDB;
GO
USE YKS_KoclukDB;
GO
SET XACT_ABORT ON;
BEGIN TRANSACTION;

CREATE TABLE dbo.Kullanicilar (
    KullaniciID INT IDENTITY(1,1) NOT NULL,
    Ad NVARCHAR(50) NOT NULL,
    Soyad NVARCHAR(50) NOT NULL,
    Email VARCHAR(100) NOT NULL,
    SifreHash VARCHAR(255) NOT NULL,
    Telefon VARCHAR(15) NULL,
    Rol VARCHAR(20) NOT NULL,
    KayitTarihi DATETIME2 NOT NULL
        CONSTRAINT DF_Kullanicilar_KayitTarihi DEFAULT SYSDATETIME(),
    CONSTRAINT PK_Kullanicilar PRIMARY KEY (KullaniciID),
    CONSTRAINT UQ_Kullanicilar_Email
        UNIQUE (Email),
    CONSTRAINT CK_Kullanicilar_Rol
        CHECK (Rol IN ('Koc','Ogrenci'))
);

CREATE TABLE dbo.Koclar (
    KocID INT IDENTITY(1,1) NOT NULL,
    KullaniciID INT NOT NULL,
    UzmanlikAlani NVARCHAR(100) NOT NULL,
    DeneyimYili INT NOT NULL,
    CONSTRAINT PK_Koclar PRIMARY KEY (KocID),
    CONSTRAINT FK_Koclar_Kullanicilar
        FOREIGN KEY (KullaniciID) REFERENCES dbo.Kullanicilar(KullaniciID),
    CONSTRAINT UQ_Koclar_KullaniciID
        UNIQUE (KullaniciID),
    CONSTRAINT CK_Koclar_Deneyim
        CHECK (DeneyimYili >= 0)
);

CREATE TABLE dbo.Okullar (
    OkulID INT IDENTITY(1,1) NOT NULL,
    OkulAdi NVARCHAR(150) NOT NULL,
    Il NVARCHAR(50) NOT NULL,
    Ilce NVARCHAR(50) NOT NULL,
    OkulTuru NVARCHAR(50) NOT NULL,
    CONSTRAINT PK_Okullar PRIMARY KEY (OkulID),
    CONSTRAINT UQ_Okullar_Il_Ilce_OkulAdi
        UNIQUE (Il, Ilce, OkulAdi)
);

CREATE TABLE dbo.Ogrenciler (
    OgrenciID INT IDENTITY(1,1) NOT NULL,
    KullaniciID INT NOT NULL,
    KocID INT NOT NULL,
    OkulID INT NOT NULL,
    DogumTarihi DATE NOT NULL,
    Sinif NVARCHAR(20) NOT NULL,
    PuanTuru VARCHAR(10) NOT NULL,
    HedefUniversite NVARCHAR(100) NOT NULL,
    HedefBolum NVARCHAR(100) NOT NULL,
    HedefSiralama INT NOT NULL,
    CONSTRAINT PK_Ogrenciler PRIMARY KEY (OgrenciID),
    CONSTRAINT FK_Ogrenciler_Kullanicilar
        FOREIGN KEY (KullaniciID) REFERENCES dbo.Kullanicilar(KullaniciID),
    CONSTRAINT FK_Ogrenciler_Koclar
        FOREIGN KEY (KocID) REFERENCES dbo.Koclar(KocID),
    CONSTRAINT FK_Ogrenciler_Okullar
        FOREIGN KEY (OkulID) REFERENCES dbo.Okullar(OkulID),
    CONSTRAINT UQ_Ogrenciler_KullaniciID
        UNIQUE (KullaniciID),
    CONSTRAINT CK_Ogrenciler_Puan
        CHECK (PuanTuru IN ('EA','SAY','SOZ')),
    CONSTRAINT CK_Ogrenciler_Sira
        CHECK (HedefSiralama > 0)
);

CREATE TABLE dbo.Dersler (
    DersID INT IDENTITY(1,1) NOT NULL,
    DersAdi NVARCHAR(50) NOT NULL,
    SinavTuru VARCHAR(10) NOT NULL,
    SoruSayisi INT NOT NULL,
    CONSTRAINT CK_Dersler_SoruSayisi CHECK (SoruSayisi > 0),
    CONSTRAINT PK_Dersler PRIMARY KEY (DersID),
    CONSTRAINT UQ_Dersler_SinavTuru_DersAdi
        UNIQUE (SinavTuru, DersAdi),
    CONSTRAINT CK_Dersler_Oturum
        CHECK (SinavTuru IN ('TYT','AYT'))
);

CREATE TABLE dbo.Konular (
    KonuID INT IDENTITY(1,1) NOT NULL,
    DersID INT NOT NULL,
    KonuAdi NVARCHAR(100) NOT NULL,
    CONSTRAINT PK_Konular PRIMARY KEY (KonuID),
    CONSTRAINT FK_Konular_Dersler
        FOREIGN KEY (DersID) REFERENCES dbo.Dersler(DersID),
    CONSTRAINT UQ_Konular_DersID_KonuAdi
        UNIQUE (DersID, KonuAdi)
);

CREATE TABLE dbo.Gorusmeler (
    GorusmeID INT IDENTITY(1,1) NOT NULL,
    OgrenciID INT NOT NULL,
    KocID INT NOT NULL,
    GorusmeTuru VARCHAR(20) NOT NULL,
    BaslangicZamani DATETIME2 NOT NULL,
    BitisZamani DATETIME2 NOT NULL,
    ZoomLink VARCHAR(500) NULL,
    Durum VARCHAR(20) NOT NULL
        CONSTRAINT DF_Gorusmeler_Durum DEFAULT 'Planlandi',
    HazirlikNotu NVARCHAR(300) NULL,
    GorusmeNotu NVARCHAR(MAX) NULL,
    CONSTRAINT PK_Gorusmeler PRIMARY KEY (GorusmeID),
    CONSTRAINT FK_Gorusmeler_Ogrenciler
        FOREIGN KEY (OgrenciID) REFERENCES dbo.Ogrenciler(OgrenciID),
    CONSTRAINT FK_Gorusmeler_Koclar
        FOREIGN KEY (KocID) REFERENCES dbo.Koclar(KocID),
    CONSTRAINT CK_Gorusmeler_Sure
        CHECK (BitisZamani > BaslangicZamani),
    CONSTRAINT CK_Gorusmeler_Durum
        CHECK (Durum IN ('Planlandi','Tamamlandi','Iptal')),
    CONSTRAINT CK_Gorusmeler_TurLink
        CHECK ((GorusmeTuru = 'Sesli' AND ZoomLink IS NULL)
            OR (GorusmeTuru = 'Goruntulu' AND ZoomLink IS NOT NULL
                AND ZoomLink LIKE 'https://_%'))
);

CREATE TABLE dbo.Mesajlar (
    MesajID INT IDENTITY(1,1) NOT NULL,
    GonderenID INT NOT NULL,
    AliciID INT NOT NULL,
    MesajIcerigi NVARCHAR(MAX) NOT NULL,
    GonderimZamani DATETIME2 NOT NULL
        CONSTRAINT DF_Mesajlar_GonderimZamani DEFAULT SYSDATETIME(),
    OkunduMu BIT NOT NULL
        CONSTRAINT DF_Mesajlar_OkunduMu DEFAULT 0,
    CONSTRAINT PK_Mesajlar PRIMARY KEY (MesajID),
    CONSTRAINT FK_Mesajlar_Kullanicilar_GonderenID
        FOREIGN KEY (GonderenID) REFERENCES dbo.Kullanicilar(KullaniciID),
    CONSTRAINT FK_Mesajlar_Kullanicilar_AliciID
        FOREIGN KEY (AliciID) REFERENCES dbo.Kullanicilar(KullaniciID),
    CONSTRAINT CK_Mesajlar_Taraflar
        CHECK (GonderenID <> AliciID)
);

CREATE TABLE dbo.CalismaProgramlari (
    ProgramID INT IDENTITY(1,1) NOT NULL,
    OgrenciID INT NOT NULL,
    ProgramAdi NVARCHAR(100) NOT NULL,
    BaslangicTarihi DATE NOT NULL,
    BitisTarihi DATE NOT NULL,
    Aciklama NVARCHAR(500) NULL,
    CONSTRAINT PK_CalismaProgramlari PRIMARY KEY (ProgramID),
    CONSTRAINT FK_CalismaProgramlari_Ogrenciler
        FOREIGN KEY (OgrenciID) REFERENCES dbo.Ogrenciler(OgrenciID),
    CONSTRAINT UQ_CalismaProgramlari_OgrenciID_BaslangicTarihi
        UNIQUE (OgrenciID, BaslangicTarihi),
    CONSTRAINT CK_CalismaProgramlari_Hafta
        CHECK (DATEDIFF(DAY, BaslangicTarihi, BitisTarihi) = 6)
);

CREATE TABLE dbo.Gorevler (
    GorevID INT IDENTITY(1,1) NOT NULL,
    ProgramID INT NOT NULL,
    KonuID INT NOT NULL,
    GorevAdi NVARCHAR(100) NOT NULL,
    GorevTarihi DATE NOT NULL,
    HedefSoruSayisi INT NOT NULL,
    HedefSureDakika INT NOT NULL,
    TamamlandiMi BIT NOT NULL
        CONSTRAINT DF_Gorevler_TamamlandiMi DEFAULT 0,
    TamamlanmaZamani DATETIME2 NULL,
    CONSTRAINT PK_Gorevler PRIMARY KEY (GorevID),
    CONSTRAINT FK_Gorevler_CalismaProgramlari
        FOREIGN KEY (ProgramID) REFERENCES dbo.CalismaProgramlari(ProgramID),
    CONSTRAINT FK_Gorevler_Konular
        FOREIGN KEY (KonuID) REFERENCES dbo.Konular(KonuID),
    CONSTRAINT CK_Gorevler_Hedef
        CHECK (HedefSoruSayisi >= 0 AND HedefSureDakika >= 0),
    CONSTRAINT CK_Gorevler_Tamamlanma
        CHECK ((TamamlandiMi = 0 AND TamamlanmaZamani IS NULL)
            OR (TamamlandiMi = 1 AND TamamlanmaZamani IS NOT NULL))
);

CREATE TABLE dbo.Denemeler (
    DenemeID INT IDENTITY(1,1) NOT NULL,
    OgrenciID INT NOT NULL,
    DenemeAdi NVARCHAR(100) NOT NULL,
    DenemeTuru VARCHAR(10) NOT NULL,
    YayinAdi NVARCHAR(100) NOT NULL,
    SinavTarihi DATE NOT NULL,
    CONSTRAINT PK_Denemeler PRIMARY KEY (DenemeID),
    CONSTRAINT FK_Denemeler_Ogrenciler
        FOREIGN KEY (OgrenciID) REFERENCES dbo.Ogrenciler(OgrenciID),
    CONSTRAINT CK_Denemeler_Tur
        CHECK (DenemeTuru IN ('TYT','AYT'))
);

CREATE TABLE dbo.DenemeSonuclari (
    SonucID INT IDENTITY(1,1) NOT NULL,
    DenemeID INT NOT NULL,
    DersID INT NOT NULL,
    DogruSayisi INT NOT NULL,
    YanlisSayisi INT NOT NULL,
    BosSayisi INT NOT NULL,
    CONSTRAINT PK_DenemeSonuclari PRIMARY KEY (SonucID),
    CONSTRAINT FK_DenemeSonuclari_Denemeler
        FOREIGN KEY (DenemeID) REFERENCES dbo.Denemeler(DenemeID),
    CONSTRAINT FK_DenemeSonuclari_Dersler
        FOREIGN KEY (DersID) REFERENCES dbo.Dersler(DersID),
    CONSTRAINT UQ_DenemeSonuclari_DenemeID_DersID
        UNIQUE (DenemeID, DersID),
    CONSTRAINT CK_DenemeSonuclari_Sayilar
        CHECK (DogruSayisi >= 0 AND YanlisSayisi >= 0 AND BosSayisi >= 0)
);

CREATE TABLE dbo.Bildirimler (
    BildirimID bigint IDENTITY PRIMARY KEY,
    KullaniciID int NOT NULL REFERENCES dbo.Kullanicilar(KullaniciID),
    Olay varchar(160) NOT NULL,
    Baslik nvarchar(100) NOT NULL,
    Detay nvarchar(300) NOT NULL,
    Hedef varchar(160) NOT NULL,
    Zaman datetime2 NOT NULL DEFAULT SYSDATETIME(),
    Okundu bit NOT NULL DEFAULT 0,
    CONSTRAINT CK_Bildirim_Hedef CHECK (Hedef LIKE '/tasks?%' OR Hedef LIKE '/meetings?%' OR Hedef LIKE '/denemeler?%'),
    CONSTRAINT UQ_Bildirim_Olay UNIQUE(KullaniciID,Olay)
);
CREATE INDEX IX_Bildirim_Gelen ON dbo.Bildirimler(KullaniciID,Okundu,BildirimID DESC);

COMMIT;
GO
