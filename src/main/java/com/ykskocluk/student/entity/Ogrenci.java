package com.ykskocluk.student.entity;

import com.ykskocluk.user.entity.Koc;
import com.ykskocluk.user.entity.Kullanici;
import jakarta.persistence.*;
import org.hibernate.annotations.Nationalized;

import java.time.LocalDate;

@Entity
@Table(name = "Ogrenciler")
public class Ogrenci {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "OgrenciID")
    private Integer ogrenciId;

    @OneToOne(optional = false)
    @JoinColumn(name = "KullaniciID", nullable = false, unique = true)
    private Kullanici kullanici;

    @ManyToOne(optional = false)
    @JoinColumn(name = "KocID", nullable = false)
    private Koc koc;

    @ManyToOne(optional = false)
    @JoinColumn(name = "OkulID", nullable = false)
    private Okul okul;

    @Column(name = "DogumTarihi", nullable = false)
    private LocalDate dogumTarihi;

    @Nationalized
    @Column(name = "Sinif", nullable = false, length = 20)
    private String sinif;

    @Column(name = "PuanTuru", nullable = false, length = 10)
    private String puanTuru;

    @Nationalized
    @Column(name = "HedefUniversite", nullable = false, length = 100)
    private String hedefUniversite;

    @Nationalized
    @Column(name = "HedefBolum", nullable = false, length = 100)
    private String hedefBolum;

    @Column(name = "HedefSiralama", nullable = false)
    private Integer hedefSiralama;

    public Ogrenci() {
    }

    public Ogrenci(Kullanici kullanici, Koc koc, Okul okul, LocalDate dogumTarihi, String sinif, String puanTuru, String hedefUniversite, String hedefBolum, Integer hedefSiralama) {
        this.kullanici = kullanici;
        this.koc = koc;
        this.okul = okul;
        this.dogumTarihi = dogumTarihi;
        this.sinif = sinif;
        this.puanTuru = puanTuru;
        this.hedefUniversite = hedefUniversite;
        this.hedefBolum = hedefBolum;
        this.hedefSiralama = hedefSiralama;
    }

    public Okul getOkul() {
        return okul;
    }

    public void setOkul(Okul okul) {
        this.okul = okul;
    }

    public LocalDate getDogumTarihi() {
        return dogumTarihi;
    }

    public void setDogumTarihi(LocalDate dogumTarihi) {
        this.dogumTarihi = dogumTarihi;
    }

    public String getSinif() {
        return sinif;
    }

    public void setSinif(String sinif) {
        this.sinif = sinif;
    }

    public String getPuanTuru() {
        return puanTuru;
    }

    public void setPuanTuru(String puanTuru) {
        this.puanTuru = puanTuru;
    }

    public String getHedefUniversite() {
        return hedefUniversite;
    }

    public void setHedefUniversite(String hedefUniversite) {
        this.hedefUniversite = hedefUniversite;
    }

    public String getHedefBolum() {
        return hedefBolum;
    }

    public void setHedefBolum(String hedefBolum) {
        this.hedefBolum = hedefBolum;
    }

    public Integer getHedefSiralama() {
        return hedefSiralama;
    }

    public void setHedefSiralama(Integer hedefSiralama) {
        this.hedefSiralama = hedefSiralama;
    }

    public Integer getOgrenciId() {
        return ogrenciId;
    }

    public Kullanici getKullanici() {
        return kullanici;
    }

    public Koc getKoc() {
        return koc;
    }
}
