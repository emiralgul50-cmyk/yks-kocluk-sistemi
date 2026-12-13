package com.ykskocluk.user.repository;

import com.ykskocluk.user.entity.Kullanici;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface KullaniciRepository extends JpaRepository<Kullanici, Integer> {

    Optional<Kullanici> findByEmail(String email);

    boolean existsByEmail(String email);

    /*(benzer kullanımlar)
    SELECT *
    FROM Kullanicilar
    WHERE Email = 'ece@example.invalid';
    */
}
