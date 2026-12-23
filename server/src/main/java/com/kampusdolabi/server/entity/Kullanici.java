package com.kampusdolabi.server.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import com.kampusdolabi.server.enums.HesapDurumu;

@Entity
@Table(name = "kullanicilar")
public class Kullanici {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String ad;

    @Column(nullable = false, length = 100)
    private String soyad;

    @Column(name = "kullanici_adi", nullable = false,
            unique = true, length = 20)
    private String kullaniciAdi;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "sifre_hash", nullable = false, length = 255)
    private String sifreHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rol_id", nullable = false)
    private Rol rol;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bolum_id")
    private Bolum bolum;

    @Column(name = "email_dogrulandi", nullable = false)
    private boolean emailDogrulandi = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "hesap_durumu", nullable = false)
    private HesapDurumu hesapDurumu = HesapDurumu.AKTIF;

    @Column(name = "olusturma_tarihi",
            insertable = false, updatable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi",
            insertable = false, updatable = false)
    private LocalDateTime guncellemeTarihi;

    public Kullanici() {
    }

    public Integer getId() {
        return id;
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

    public String getKullaniciAdi() {
        return kullaniciAdi;
    }

    public void setKullaniciAdi(String kullaniciAdi) {
        this.kullaniciAdi = kullaniciAdi;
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

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }

    public Bolum getBolum() {
        return bolum;
    }

    public void setBolum(Bolum bolum) {
        this.bolum = bolum;
    }

    public boolean isEmailDogrulandi() {
        return emailDogrulandi;
    }

    public void setEmailDogrulandi(boolean emailDogrulandi) {
        this.emailDogrulandi = emailDogrulandi;
    }

    public HesapDurumu getHesapDurumu() {
        return hesapDurumu;
    }

    public void setHesapDurumu(HesapDurumu hesapDurumu) {
        this.hesapDurumu = hesapDurumu;
    }

    public LocalDateTime getOlusturmaTarihi() {
        return olusturmaTarihi;
    }

    public LocalDateTime getGuncellemeTarihi() {
        return guncellemeTarihi;
    }
}
