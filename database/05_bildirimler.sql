-- SSMS: hedef veritabanını önce elle seçin.
SET XACT_ABORT ON;
IF DB_NAME() NOT IN (N'YKS_KoclukDB',N'YKS_KoclukDB_Test') THROW 51000,N'Hedef veritabanını kontrol edin.',1;
IF @@TRANCOUNT<>0 THROW 51001,N'Yeni sorgu penceresi kullanın.',1;
BEGIN TRY
    BEGIN TRANSACTION;
    IF COL_LENGTH('dbo.Kullanicilar','KullaniciID') IS NULL THROW 51002,N'Kullanıcı tablosu bulunamadı.',1;
    IF OBJECT_ID(N'dbo.Bildirimler',N'U') IS NULL
    BEGIN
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
    END;
    IF (SELECT COUNT(*) FROM sys.columns WHERE object_id=OBJECT_ID('dbo.Bildirimler')
        AND name IN ('BildirimID','KullaniciID','Baslik','Detay','Hedef','Olay','Zaman','Okundu'))<>8
        OR (SELECT COUNT(*) FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.Bildirimler')
            AND name IN ('IX_Bildirim_Gelen','UQ_Bildirim_Olay') AND is_disabled=0)<>2
        OR NOT EXISTS(SELECT 1 FROM sys.foreign_keys WHERE parent_object_id=OBJECT_ID('dbo.Bildirimler')
            AND referenced_object_id=OBJECT_ID('dbo.Kullanicilar') AND is_disabled=0)
        THROW 51003,N'Bildirim yapısı uyumsuz.',1;
    COMMIT;
END TRY
BEGIN CATCH
    IF XACT_STATE()<>0 ROLLBACK;
    THROW;
END CATCH;
