package com.ykskocluk.repository;

import com.ykskocluk.user.repository.KullaniciRepository;
import com.ykskocluk.user.repository.KocRepository;
import com.ykskocluk.student.repository.OgrenciRepository;
import com.ykskocluk.student.repository.OkulRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ykskocluk.user.entity.Kullanici;
import com.ykskocluk.user.entity.Koc;
import com.ykskocluk.student.entity.Ogrenci;

import java.util.List;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:yks;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create"})
@org.springframework.transaction.annotation.Transactional
@org.springframework.test.context.jdbc.Sql("/repository.sql")
public class RepositoryTest {

    @Autowired
    private KullaniciRepository kullaniciRepository;

    @Autowired
    private KocRepository kocRepository;

    @Autowired
    private OgrenciRepository ogrenciRepository;

    @Autowired
    private OkulRepository okulRepository;

    @Test
    void kayitSayilariTest() {

        assertEquals(3, kullaniciRepository.count());
        assertEquals(1, kocRepository.count());
        assertEquals(2, ogrenciRepository.count());
        assertEquals(1, okulRepository.count());

    }

    @Test
    void emailIleKullaniciBulmaTest() {

        Kullanici kullanici = kullaniciRepository
                .findByEmail("ece@example.invalid")
                .orElseThrow();

        assertEquals("Ece", kullanici.getAd());
        assertEquals("Gün", kullanici.getSoyad());
        assertEquals("Ogrenci", kullanici.getRol());

    }

    @Test
    void kocaAitOgrencileriListelemeTest() {

        Kullanici kullanici = kullaniciRepository
                .findByEmail("ada@example.invalid")
                .orElseThrow();

        Koc koc = kocRepository
                .findByKullanici_KullaniciId(kullanici.getKullaniciId())
                .orElseThrow();

        List<Ogrenci> ogrenciler = ogrenciRepository
                .findByKoc_KocId(koc.getKocId());

        assertEquals(2, ogrenciler.size());

        for (Ogrenci ogrenci : ogrenciler) {
            System.out.println(
                    ogrenci.getKullanici().getAd() + " " +
                            ogrenci.getKullanici().getSoyad()
            );
        }
    }

    @Test
    void ogrenciOkulBilgisiTest() {

        Kullanici kullanici = kullaniciRepository
                .findByEmail("ece@example.invalid")
                .orElseThrow();

        Ogrenci ogrenci = ogrenciRepository
                .findByKullanici_KullaniciId(kullanici.getKullaniciId())
                .orElseThrow();

        assertEquals("Örnek Ufuk Anadolu Lisesi",
                ogrenci.getOkul().getOkulAdi());

        assertEquals("İstanbul", ogrenci.getOkul().getIl());

        assertEquals("Kadıköy", ogrenci.getOkul().getIlce());

        assertEquals("SAY", ogrenci.getPuanTuru());

        assertEquals("İTÜ", ogrenci.getHedefUniversite());

    }

    @Test
    void puanTuruneGoreOgrenciFiltrelemeTest() {

        Kullanici kullanici = kullaniciRepository
                .findByEmail("ada@example.invalid")
                .orElseThrow();

        Koc koc = kocRepository
                .findByKullanici_KullaniciId(kullanici.getKullaniciId())
                .orElseThrow();

        List<Ogrenci> ogrenciler = ogrenciRepository
                .findByKoc_KocIdAndPuanTuru(koc.getKocId(), "SAY");

        assertEquals(1, ogrenciler.size());

        assertEquals("Ece", ogrenciler.get(0)
                .getKullanici().getAd());

        assertEquals("Gün", ogrenciler.get(0)
                .getKullanici().getSoyad());

        assertEquals("SAY", ogrenciler.get(0).getPuanTuru());

    }
}