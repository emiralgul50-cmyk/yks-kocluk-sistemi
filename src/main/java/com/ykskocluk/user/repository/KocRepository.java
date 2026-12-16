package com.ykskocluk.user.repository;

import com.ykskocluk.user.entity.Koc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface KocRepository extends JpaRepository<Koc, Integer> {

    @Query(value = """
            SELECT *
            FROM Koclar
            WHERE KullaniciID = :kullaniciId
            """, nativeQuery = true)
    Optional<Koc> findByKullanici_KullaniciId(
            @Param("kullaniciId") Integer kullaniciId);

    @Override
    @Query(value = "SELECT * FROM Koclar WHERE KocID = :id", nativeQuery = true)
    Optional<Koc> findById(@Param("id") Integer id);
}
