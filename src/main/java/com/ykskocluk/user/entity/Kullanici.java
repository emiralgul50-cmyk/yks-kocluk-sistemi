package com.ykskocluk.user.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.Nationalized;


@Entity
@Table(name = "Kullanicilar")
public class Kullanici {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "KullaniciID")
    private Integer kullaniciId;

    @Nationalized
    @Column(name = "Ad", nullable = false, length = 50)
    private String ad;

    @Nationalized
    @Column(name = "Soyad", nullable = false, length = 50)
    private String soyad;

    @Column(name = "Email", nullable = false, unique = true, length = 100)
    private String email;

    @Column(name = "SifreHash", nullable = false, length = 255)
    private String sifreHash;

    @Column(name = "Telefon", length = 15)
    private String telefon;

    @Column(name = "Rol", nullable = false, length = 20)
    private String rol;

    @Column(name = "KayitTarihi", nullable = false,
            insertable = false, updatable = false)
    private LocalDateTime kayitTarihi;

    public Kullanici() {
    }

    public Kullanici(String ad, String soyad, String email,
                     String sifreHash, String telefon, String rol) {
        this.ad = ad;
        this.soyad = soyad;
        this.email = email;
        this.sifreHash = sifreHash;
        this.telefon = telefon;
        this.rol = rol;
    }

    public String getAd() {
        return ad;
    }

    public void setAd(String ad) {
        this.ad = ad;
    }

    public String getSoyad() {
        return soyad;
    }

    public void setSoyad(String soyad) {
        this.soyad = soyad;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSifreHash() {
        return sifreHash;
    }

    public void setSifreHash(String sifreHash) {
        this.sifreHash = sifreHash;
    }

    public String getTelefon() {
        return telefon;
    }

    public void setTelefon(String telefon) {
        this.telefon = telefon;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public Integer getKullaniciId() {
        return kullaniciId;
    }

    public LocalDateTime getKayitTarihi() {
        return kayitTarihi;
    }
}
