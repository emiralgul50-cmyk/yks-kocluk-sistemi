INSERT INTO Kullanicilar(KullaniciID,Ad,Soyad,Email,SifreHash,Rol,KayitTarihi) VALUES
(1,'Ada','Yalın','ada@example.invalid',RANDOM_UUID(),'Koc',CURRENT_TIMESTAMP),
(2,'Ece','Gün','ece@example.invalid',RANDOM_UUID(),'Ogrenci',CURRENT_TIMESTAMP),
(3,'Can','Koru','can@example.invalid',RANDOM_UUID(),'Ogrenci',CURRENT_TIMESTAMP);
INSERT INTO Koclar(KocID,KullaniciID,UzmanlikAlani,DeneyimYili) VALUES(1,1,'Test',1);
INSERT INTO Okullar(OkulID,OkulAdi,Il,Ilce,OkulTuru) VALUES(1,'Örnek Ufuk Anadolu Lisesi','İstanbul','Kadıköy','Anadolu');
INSERT INTO Ogrenciler(OgrenciID,KullaniciID,KocID,OkulID,DogumTarihi,Sinif,PuanTuru,HedefUniversite,HedefBolum,HedefSiralama)
VALUES(1,2,1,1,'2008-01-01','12','SAY','İTÜ','Test',1000),(2,3,1,1,'2008-01-01','12','EA','Test','Test',2000);
