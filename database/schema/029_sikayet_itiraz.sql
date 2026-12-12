USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS sikayetler (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    sikayet_eden_id INT NOT NULL,

    sikayet_edilen_id INT NOT NULL,

    ilan_id INT NULL,

    satis_siparis_id BIGINT NULL,

    takas_islem_id BIGINT NULL,

    kiralama_islem_id BIGINT NULL,

    sikayet_turu ENUM(
        'DOLANDIRICILIK',
        'YANILTICI_ILAN',
        'UYGUNSUZ_ICERIK',
        'HAKARET_TACIZ',
        'BULUSMAYA_GELMEME',
        'GIZLI_KUSUR',
        'URUN_HASARI',
        'GEC_IADE',
        'IADE_ETMEME',
        'ODEME_SORUNU',
        'DIGER'
    ) NOT NULL,

    aciklama VARCHAR(2000) NOT NULL,

    durum ENUM(
        'BEKLIYOR',
        'INCELENIYOR',
        'KANIT_BEKLENIYOR',
        'KARARA_BAGLANDI',
        'REDDEDILDI',
        'ITIRAZ_EDILDI',
        'KAPATILDI'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    atanan_admin_id INT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    inceleme_baslangic_tarihi DATETIME NULL,

    kapanma_tarihi DATETIME NULL,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (sikayet_eden_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (sikayet_edilen_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    FOREIGN KEY (satis_siparis_id)
        REFERENCES satis_siparisleri(id),

    FOREIGN KEY (takas_islem_id)
        REFERENCES takas_islemleri(id),

    FOREIGN KEY (kiralama_islem_id)
        REFERENCES kiralama_islemleri(id),

    FOREIGN KEY (atanan_admin_id)
        REFERENCES kullanicilar(id),

    CHECK (sikayet_eden_id <> sikayet_edilen_id),

    CHECK (CHAR_LENGTH(TRIM(aciklama)) > 0),

    CHECK (
        (satis_siparis_id IS NOT NULL) +
        (takas_islem_id IS NOT NULL) +
        (kiralama_islem_id IS NOT NULL) <= 1
    ),

    INDEX idx_sikayet_kuyrugu
        (durum, olusturma_tarihi),

    INDEX idx_admin_sikayetleri
        (atanan_admin_id, durum)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sikayet_kanitlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    sikayet_id BIGINT NOT NULL,

    yukleyen_id INT NOT NULL,

    dosya_yolu VARCHAR(500) NOT NULL,

    dosya_formati ENUM(
        'JPG',
        'PNG',
        'WEBP'
    ) NOT NULL,

    dosya_boyutu INT UNSIGNED NOT NULL,

    sira_no INT NOT NULL,

    aciklama VARCHAR(500) NULL,

    yukleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (sikayet_id)
        REFERENCES sikayetler(id),

    FOREIGN KEY (yukleyen_id)
        REFERENCES kullanicilar(id),

    UNIQUE (sikayet_id, sira_no),

    CHECK (sira_no BETWEEN 1 AND 5),

    CHECK (
        dosya_boyutu BETWEEN 1 AND 5242880
    )

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sikayet_odeme_blokeleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    sikayet_id BIGINT NOT NULL,

    guvenceli_odeme_id BIGINT NOT NULL,

    bloke_nedeni VARCHAR(500) NOT NULL,

    durum ENUM(
        'DONDURULDU',
        'SERBEST_BIRAKILDI',
        'IADE_EDILDI'
    ) NOT NULL DEFAULT 'DONDURULDU',

    dondurma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    cozum_tarihi DATETIME NULL,

    cozen_admin_id INT NULL,

    cozum_aciklamasi VARCHAR(500) NULL,

    FOREIGN KEY (sikayet_id)
        REFERENCES sikayetler(id),

    FOREIGN KEY (guvenceli_odeme_id)
        REFERENCES guvenceli_odemeler(id),

    FOREIGN KEY (cozen_admin_id)
        REFERENCES kullanicilar(id),

    UNIQUE (sikayet_id, guvenceli_odeme_id),

    CHECK (
        (durum = 'DONDURULDU'
            AND cozum_tarihi IS NULL)
        OR
        (durum IN (
            'SERBEST_BIRAKILDI',
            'IADE_EDILDI'
        )
            AND cozum_tarihi IS NOT NULL
            AND cozen_admin_id IS NOT NULL)
    ),

    CHECK (
        cozum_tarihi IS NULL
        OR cozum_tarihi >= dondurma_tarihi
    ),

    INDEX idx_odeme_bloke_durum
        (guvenceli_odeme_id, durum)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sikayet_kararlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    sikayet_id BIGINT NOT NULL UNIQUE,

    karar_veren_admin_id INT NOT NULL,

    karar ENUM(
        'KABUL_EDILDI',
        'KISMEN_KABUL_EDILDI',
        'REDDEDILDI'
    ) NOT NULL,

    karar_aciklamasi VARCHAR(2000) NOT NULL,

    karar_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    itiraz_son_tarihi DATETIME NOT NULL,

    FOREIGN KEY (sikayet_id)
        REFERENCES sikayetler(id),

    FOREIGN KEY (karar_veren_admin_id)
        REFERENCES kullanicilar(id),

    CHECK (
        CHAR_LENGTH(TRIM(karar_aciklamasi)) > 0
    ),

    CHECK (
        itiraz_son_tarihi =
        DATE_ADD(karar_tarihi, INTERVAL 7 DAY)
    )

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kullanici_yaptirimlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    sikayet_karar_id BIGINT NOT NULL,

    uygulayan_admin_id INT NOT NULL,

    yaptirim_turu ENUM(
        'UYARI',
        'ISLEM_KISITLAMASI',
        'HESAP_ASKIYA_ALMA',
        'KALICI_KAPATMA'
    ) NOT NULL,

    sure_gun INT NULL,

    neden VARCHAR(1000) NOT NULL,

    baslangic_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    bitis_tarihi DATETIME NULL,

    durum ENUM(
        'ONAY_BEKLIYOR',
        'AKTIF',
        'TAMAMLANDI',
        'IPTAL_EDILDI'
    ) NOT NULL DEFAULT 'ONAY_BEKLIYOR',

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (sikayet_karar_id)
        REFERENCES sikayet_kararlari(id),

    FOREIGN KEY (uygulayan_admin_id)
        REFERENCES kullanicilar(id),

    CHECK (
        CHAR_LENGTH(TRIM(neden)) > 0
    ),

    CHECK (
        (
            yaptirim_turu IN (
                'ISLEM_KISITLAMASI',
                'HESAP_ASKIYA_ALMA'
            )
            AND sure_gun IS NOT NULL
            AND sure_gun IN (1, 3, 7, 15, 30)
            AND bitis_tarihi IS NOT NULL
            AND bitis_tarihi =
                DATE_ADD(
                    baslangic_tarihi,
                    INTERVAL sure_gun DAY
                )
        )
        OR
        (
            yaptirim_turu IN (
                'UYARI',
                'KALICI_KAPATMA'
            )
            AND sure_gun IS NULL
            AND bitis_tarihi IS NULL
        )
    ),

    INDEX idx_kullanici_yaptirimlari
        (kullanici_id, durum)

) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS sikayet_itirazlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    sikayet_karar_id BIGINT NOT NULL UNIQUE,

    itiraz_eden_id INT NOT NULL,

    itiraz_aciklamasi VARCHAR(2000) NOT NULL,

    atanan_admin_id INT NULL,

    durum ENUM(
        'BEKLIYOR',
        'INCELENIYOR',
        'SONUCLANDI'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    inceleme_tarihi DATETIME NULL,

    sonuclanma_tarihi DATETIME NULL,

    FOREIGN KEY (sikayet_karar_id)
        REFERENCES sikayet_kararlari(id),

    FOREIGN KEY (itiraz_eden_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (atanan_admin_id)
        REFERENCES kullanicilar(id),

    CHECK (
        CHAR_LENGTH(TRIM(itiraz_aciklamasi)) > 0
    ),

    INDEX idx_itiraz_kuyrugu
        (durum, olusturma_tarihi)

) ENGINE=InnoDB;


CREATE TABLE IF NOT EXISTS itiraz_kararlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    itiraz_id BIGINT NOT NULL UNIQUE,

    karar_veren_admin_id INT NOT NULL,

    karar ENUM(
        'KARAR_ONANDI',
        'KARAR_DEGISTIRILDI',
        'KARAR_IPTAL_EDILDI'
    ) NOT NULL,

    yeni_karar ENUM(
        'KABUL_EDILDI',
        'KISMEN_KABUL_EDILDI',
        'REDDEDILDI'
    ) NULL,

    karar_aciklamasi VARCHAR(2000) NOT NULL,

    karar_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (itiraz_id)
        REFERENCES sikayet_itirazlari(id),

    FOREIGN KEY (karar_veren_admin_id)
        REFERENCES kullanicilar(id),

    CHECK (
        CHAR_LENGTH(TRIM(karar_aciklamasi)) > 0
    ),

    CHECK (
        (karar = 'KARAR_DEGISTIRILDI'
            AND yeni_karar IS NOT NULL)
        OR
        (karar <> 'KARAR_DEGISTIRILDI'
            AND yeni_karar IS NULL)
    )

) ENGINE=InnoDB;


CREATE TABLE IF NOT EXISTS sikayet_gecmisi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    sikayet_id BIGINT NOT NULL,

    islem_yapan_id INT NULL,

    islem_turu ENUM(
        'SIKAYET_OLUSTURULDU',
        'KANIT_EKLENDI',
        'ADMIN_ATANDI',
        'INCELEME_BASLADI',
        'KANIT_ISTENDI',
        'ODEME_DONDURULDU',
        'ODEME_SERBEST_BIRAKILDI',
        'ODEME_IADE_EDILDI',
        'KARAR_VERILDI',
        'YAPTIRIM_UYGULANDI',
        'YAPTIRIM_IPTAL_EDILDI',
        'ITIRAZ_OLUSTURULDU',
        'ITIRAZ_ADMIN_ATANDI',
        'ITIRAZ_SONUCLANDI',
        'SIKAYET_KAPATILDI'
    ) NOT NULL,

    onceki_durum VARCHAR(50) NULL,

    sonraki_durum VARCHAR(50) NULL,

    aciklama VARCHAR(1000) NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (sikayet_id)
        REFERENCES sikayetler(id),

    FOREIGN KEY (islem_yapan_id)
        REFERENCES kullanicilar(id),

    INDEX idx_sikayet_gecmisi
        (sikayet_id, olusturma_tarihi)

) ENGINE=InnoDB;