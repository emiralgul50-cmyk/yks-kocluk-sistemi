package com.ykskocluk.user.repository;

import com.ykskocluk.user.entity.Koc;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface KocRepository extends JpaRepository<Koc,Integer> {

    Optional<Koc> findByKullanici_KullaniciId(Integer kullaniciId);

    /*
    SELECT *
    FROM Koclar
    WHERE KullaniciID = 1;
    */

}
