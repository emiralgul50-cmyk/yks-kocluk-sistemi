package com.ykskocluk.student.repository;

import com.ykskocluk.student.entity.Ogrenci;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OgrenciRepository extends JpaRepository<Ogrenci, Integer> {

    List<Ogrenci> findByKoc_KocId(Integer kocId);

    /*
    SELECT *
    FROM Ogrenciler
    WHERE KocID = 1;
     */

    Optional<Ogrenci> findByKullanici_KullaniciId(Integer kullaniciId);

    Optional<Ogrenci> findByOgrenciIdAndKoc_KocId(
            Integer ogrenciId, Integer kocId);

    List<Ogrenci> findByKoc_KocIdAndPuanTuru(
            Integer kocId, String puanTuru);

    /*
    SELECT *
    FROM Ogrenciler
    WHERE OgrenciID = 1
    AND PuanTuru = 'SAY';
     */

    long countByKoc_KocId(Integer kocId);
}
