package com.ykskocluk.student.repository;

import com.ykskocluk.student.entity.Okul;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OkulRepository extends JpaRepository<Okul,Integer>{

    List<Okul> findByIl(String il);

    /*
    SELECT *
    FROM Okullar
    WHERE Il = N'İstanbul';
     */

    List<Okul> findByIlAndIlce(String il, String ilce);

    /*
    SELECT *
    FROM Okullar
    WHERE Il = N'İstanbul'
    AND Ilce = N'Kadıköy';
     */

    boolean existsByIlAndIlceAndOkulAdi(
            String il, String ilce, String okulAdi);

}
