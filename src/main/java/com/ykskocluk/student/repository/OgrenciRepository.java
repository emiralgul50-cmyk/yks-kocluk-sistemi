package com.ykskocluk.student.repository;

import com.ykskocluk.student.entity.Ogrenci;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OgrenciRepository extends JpaRepository<Ogrenci, Integer> {

    @Query(value = """
            SELECT * FROM Ogrenciler
            WHERE KocID = :kocId
            """, nativeQuery = true)
    List<Ogrenci> findByKoc_KocId(
            @Param("kocId") Integer kocId);

    @Query(value = """
            SELECT * FROM Ogrenciler
            WHERE KullaniciID = :kullaniciId
            """, nativeQuery = true)
    Optional<Ogrenci> findByKullanici_KullaniciId(
            @Param("kullaniciId") Integer kullaniciId);

    @Query(value = """
            SELECT * FROM Ogrenciler
            WHERE OgrenciID = :ogrenciId
            AND KocID = :kocId
            """, nativeQuery = true)
    Optional<Ogrenci> findByOgrenciIdAndKoc_KocId(
            @Param("ogrenciId") Integer ogrenciId,
            @Param("kocId") Integer kocId);

    @Query(value = """
            SELECT * FROM Ogrenciler
            WHERE KocID = :kocId
            AND PuanTuru = :puanTuru
            """, nativeQuery = true)
    List<Ogrenci> findByKoc_KocIdAndPuanTuru(
            @Param("kocId") Integer kocId,
            @Param("puanTuru") String puanTuru);

    @Query(value = """
            SELECT COUNT(*) FROM Ogrenciler
            WHERE KocID = :kocId
            """, nativeQuery = true)
    long countByKoc_KocId(
            @Param("kocId") Integer kocId);

    @Override
    @Query(value = "SELECT * FROM Ogrenciler WHERE OgrenciID = :id", nativeQuery = true)
    Optional<Ogrenci> findById(@Param("id") Integer id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE Ogrenciler
            SET OkulID = :school, HedefUniversite = :university, HedefBolum = :department,
                HedefSiralama = :ranking, PuanTuru = :scoreType
            WHERE OgrenciID = :student AND KocID = :coach
            """, nativeQuery = true)
    int updateGoals(@Param("student") int student, @Param("coach") int coach,
                    @Param("school") int school, @Param("university") String university,
                    @Param("department") String department, @Param("ranking") int ranking,
                    @Param("scoreType") String scoreType);
}
