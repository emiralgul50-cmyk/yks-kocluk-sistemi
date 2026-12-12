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

@SpringBootTest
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
}