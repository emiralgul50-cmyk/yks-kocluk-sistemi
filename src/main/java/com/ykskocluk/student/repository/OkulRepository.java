package com.ykskocluk.student.repository;

import com.ykskocluk.student.entity.Okul;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OkulRepository extends JpaRepository<Okul, Integer> {

    @Query(value = """
            SELECT * FROM Okullar
            WHERE Il = :il
            """, nativeQuery = true)
    List<Okul> findByIl(@Param("il") String il);

    @Query(value = """
            SELECT * FROM Okullar
            WHERE Il = :il AND Ilce = :ilce
            """, nativeQuery = true)
    List<Okul> findByIlAndIlce(
            @Param("il") String il,
            @Param("ilce") String ilce);

    @Query(value = """
            SELECT CAST(
                CASE WHEN EXISTS (
                    SELECT 1 FROM Okullar
                    WHERE Il = :il
                    AND Ilce = :ilce
                    AND OkulAdi = :okulAdi
                ) THEN 1 ELSE 0 END
            AS BIT)
            """, nativeQuery = true)
    boolean existsByIlAndIlceAndOkulAdi(
            @Param("il") String il,
            @Param("ilce") String ilce,
            @Param("okulAdi") String okulAdi);

    @Override
    @Query(value = "SELECT * FROM Okullar WHERE OkulID = :id", nativeQuery = true)
    Optional<Okul> findById(@Param("id") Integer id);

    @Override
    @Query(value = "SELECT * FROM Okullar ORDER BY OkulAdi, OkulID", nativeQuery = true)
    List<Okul> findAll();
}
