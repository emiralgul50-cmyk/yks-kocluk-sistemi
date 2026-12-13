package com.ykskocluk.student.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Nationalized;

@Entity
@Table(
        name = "Okullar",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "UQ_Okullar_Il_Ilce_OkulAdi",
                        columnNames = {"Il", "Ilce", "OkulAdi"}
                )
        }
)

public class Okul {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "OkulID")
    private Integer okulId;

    @Nationalized
    @Column(name = "OkulAdi", nullable = false, length = 150)
    private String okulAdi;

    @Nationalized
    @Column(name = "Il", nullable = false, length = 50)
    private String il;

    @Nationalized
    @Column(name = "Ilce", nullable = false, length = 50)
    private String ilce;

    @Nationalized
    @Column(name = "OkulTuru", nullable = false, length = 50)
    private String okulTuru;

    public Okul() {
    }

    public Okul(String okulAdi, String il, String ilce, String okulTuru) {
        this.okulAdi = okulAdi;
        this.il = il;
        this.ilce = ilce;
        this.okulTuru = okulTuru;
    }

    public String getOkulAdi() {
        return okulAdi;
    }

    public void setOkulAdi(String okulAdi) {
        this.okulAdi = okulAdi;
    }

    public String getIl() {
        return il;
    }

    public void setIl(String il) {
        this.il = il;
    }

    public String getIlce() {
        return ilce;
    }

    public void setIlce(String ilce) {
        this.ilce = ilce;
    }

    public String getOkulTuru() {
        return okulTuru;
    }

    public void setOkulTuru(String okulTuru) {
        this.okulTuru = okulTuru;
    }

    public Integer getOkulID() {
        return okulId;
    }
}
