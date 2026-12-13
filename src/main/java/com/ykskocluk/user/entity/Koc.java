package com.ykskocluk.user.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CollectionIdMutability;
import org.hibernate.annotations.Nationalized;

@Entity
@Table(name = "Koclar")
public class Koc {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "KocID")
    private Integer kocId;

    @OneToOne(optional = false)
    @JoinColumn(name = "KullaniciID", nullable = false, unique = true)
    private Kullanici kullanici;

    @Nationalized
    @Column(name = "UzmanlikAlani", nullable = false, length = 100)
    private String uzmanlikAlani;

    @Column(name = "DeneyimYili", nullable = false)
    private Integer deneyimYili;

    public Koc() {
    }

    public Koc(Kullanici kullanici, String uzmanlikAlani,
               Integer deneyimYili) {
        this.kullanici = kullanici;
        this.uzmanlikAlani = uzmanlikAlani;
        this.deneyimYili = deneyimYili;
    }

    public String getUzmanlikAlani() {
        return uzmanlikAlani;
    }

    public void setUzmanlikAlani(String uzmanlikAlani) {
        this.uzmanlikAlani = uzmanlikAlani;
    }

    public Integer getDeneyimYili() {
        return deneyimYili;
    }

    public void setDeneyimYili(Integer deneyimYili) {
        this.deneyimYili = deneyimYili;
    }

    public Integer getKocId() {
        return kocId;
    }

    public Kullanici getKullanici() {
        return kullanici;
    }
}
