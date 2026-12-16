package com.ykskocluk.user.repository;

import com.ykskocluk.user.entity.Kullanici;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface KullaniciRepository extends JpaRepository<Kullanici, Integer> {

    @Query(value = "SELECT * FROM Kullanicilar WHERE Email = :email",
            nativeQuery = true)
    Optional<Kullanici> findByEmail(@Param("email") String email);

    @Query(value = """
            SELECT CAST(
                CASE WHEN EXISTS (
                    SELECT 1 FROM Kullanicilar WHERE Email = :email
                ) THEN 1 ELSE 0 END
            AS BIT)
            """, nativeQuery = true)
    boolean existsByEmail(@Param("email") String email);
}