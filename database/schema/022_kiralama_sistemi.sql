USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS kiralama_talepleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    ilan_id INT NOT NULL,

    kiralayan_id INT NOT NULL,

    kiraya_veren_id INT NOT NULL,

    baslangic_tarihi DATE NOT NULL,

    bitis_tarihi DATE NOT NULL,

    gun_sayisi INT NOT NULL,

    gunluk_ucret DECIMAL(12,2) NOT NULL,

    kiralama_tutari DECIMAL(12,2) NOT NULL,

    depozito DECIMAL(12,2) NOT NULL,

    mesaj VARCHAR(500) NULL,

    durum ENUM(
        'BEKLIYOR',
        'KABUL_EDILDI',
        'REDDEDILDI',
        'IPTAL_EDILDI',
        'SURESI_DOLDU',
        'ODENDI'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    son_gecerlilik_tarihi DATETIME NOT NULL,

    kabul_tarihi DATETIME NULL,

    odeme_son_tarihi DATETIME NULL,

    FOREIGN KEY (ilan_id)
        REFERENCES ilan_kiralama(ilan_id),

    FOREIGN KEY (kiralayan_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (kiraya_veren_id)
        REFERENCES kullanicilar(id),

    CHECK (kiralayan_id <> kiraya_veren_id),

    CHECK (bitis_tarihi >= baslangic_tarihi),

    CHECK (gun_sayisi BETWEEN 1 AND 30),

    CHECK (
        gun_sayisi =
        DATEDIFF(bitis_tarihi, baslangic_tarihi) + 1
    ),

    CHECK (gunluk_ucret > 0),

    CHECK (kiralama_tutari > 0),

    CHECK (depozito > 0),

    INDEX idx_kiralama_talep
        (ilan_id, durum)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kiralama_islemleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kiralama_talep_id BIGINT NOT NULL,

    durum ENUM(
        'ODEME_BEKLIYOR',
        'ODEME_ALINDI',
        'TESLIMAT_BEKLIYOR',
        'KIRALAMA_AKTIF',
        'IADE_BEKLIYOR',
        'GECIKMIS',
        'INCELEMEDE',
        'TAMAMLANDI',
        'IPTAL_EDILDI',
        'IADE_EDILDI',
        'SURESI_DOLDU'
    ) NOT NULL DEFAULT 'ODEME_BEKLIYOR',

    guncel_bitis_tarihi DATE NOT NULL,

    toplam_kiralama_tutari DECIMAL(12,2) NOT NULL,

    depozito DECIMAL(12,2) NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    odeme_tarihi DATETIME NULL,

    teslimat_tarihi DATETIME NULL,

    planlanan_iade_tarihi DATETIME NULL,

    gercek_iade_tarihi DATETIME NULL,

    tamamlanma_tarihi DATETIME NULL,

    iptal_tarihi DATETIME NULL,

    iptal_nedeni VARCHAR(255) NULL,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (kiralama_talep_id)
        REFERENCES kiralama_talepleri(id),

    UNIQUE (kiralama_talep_id),

    CHECK (toplam_kiralama_tutari > 0),

    CHECK (depozito > 0),

    INDEX idx_kiralama_durum (durum),

    INDEX idx_kiralama_iade
        (durum, planlanan_iade_tarihi)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kiralama_rezervasyonlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kiralama_islem_id BIGINT NOT NULL,

    ilan_id INT NOT NULL,

    baslangic_tarihi DATE NOT NULL,

    bitis_tarihi DATE NOT NULL,

    temizlik_bitis_tarihi DATE NOT NULL,

    durum ENUM(
        'GECICI',
        'ONAYLANDI',
        'AKTIF',
        'TAMAMLANDI',
        'IPTAL_EDILDI',
        'SURESI_DOLDU'
    ) NOT NULL DEFAULT 'GECICI',

    rezervasyon_son_tarihi DATETIME NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (kiralama_islem_id)
        REFERENCES kiralama_islemleri(id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilan_kiralama(ilan_id),

    UNIQUE (kiralama_islem_id),

    CHECK (bitis_tarihi >= baslangic_tarihi),

    CHECK (
        temizlik_bitis_tarihi =
        DATE_ADD(bitis_tarihi, INTERVAL 1 DAY)
    ),

    INDEX idx_kiralama_rezervasyon
        (ilan_id, durum, baslangic_tarihi, bitis_tarihi)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kiralama_odemeleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kiralama_islem_id BIGINT NOT NULL,

    guvenceli_odeme_id BIGINT NOT NULL,

    odeme_turu ENUM(
        'KIRALAMA_UCRETI',
        'DEPOZITO',
        'SURE_UZATMA'
    ) NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (kiralama_islem_id)
        REFERENCES kiralama_islemleri(id),

    FOREIGN KEY (guvenceli_odeme_id)
        REFERENCES guvenceli_odemeler(id),

    UNIQUE (guvenceli_odeme_id),

    INDEX idx_kiralama_odeme
        (kiralama_islem_id, odeme_turu)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kiralama_odemeleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kiralama_islem_id BIGINT NOT NULL,

    guvenceli_odeme_id BIGINT NOT NULL,

    odeme_turu ENUM(
        'KIRALAMA_UCRETI',
        'DEPOZITO',
        'UZATMA_UCRETI'
    ) NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (kiralama_islem_id)
        REFERENCES kiralama_islemleri(id),

    FOREIGN KEY (guvenceli_odeme_id)
        REFERENCES guvenceli_odemeler(id),

    UNIQUE (guvenceli_odeme_id),

    INDEX idx_kiralama_odeme
        (kiralama_islem_id, odeme_turu)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kiralama_uzatma_talepleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kiralama_islem_id BIGINT NOT NULL,

    eski_bitis_tarihi DATE NOT NULL,

    yeni_bitis_tarihi DATE NOT NULL,

    ek_gun_sayisi INT NOT NULL,

    ek_ucret DECIMAL(12,2) NOT NULL,

    mesaj VARCHAR(500) NULL,

    durum ENUM(
        'BEKLIYOR',
        'KABUL_EDILDI',
        'REDDEDILDI',
        'IPTAL_EDILDI',
        'SURESI_DOLDU',
        'ODENDI'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    kiralama_odeme_id BIGINT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    son_gecerlilik_tarihi DATETIME NOT NULL,

    cevap_tarihi DATETIME NULL,

    odeme_son_tarihi DATETIME NULL,

    odeme_tarihi DATETIME NULL,

    FOREIGN KEY (kiralama_islem_id)
        REFERENCES kiralama_islemleri(id),

    FOREIGN KEY (kiralama_odeme_id)
        REFERENCES kiralama_odemeleri(id),

    UNIQUE (kiralama_odeme_id),

    CHECK (yeni_bitis_tarihi > eski_bitis_tarihi),

    CHECK (ek_gun_sayisi BETWEEN 1 AND 29),

    CHECK (
        ek_gun_sayisi =
        DATEDIFF(yeni_bitis_tarihi, eski_bitis_tarihi)
    ),

    CHECK (ek_ucret > 0),

    INDEX idx_kiralama_uzatma
        (kiralama_islem_id, durum)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kiralama_teslimatlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kiralama_islem_id BIGINT NOT NULL,

    teslimat_turu ENUM(
        'TESLIM',
        'IADE'
    ) NOT NULL,

    kiralayan_onay BOOLEAN NOT NULL DEFAULT FALSE,

    kiraya_veren_onay BOOLEAN NOT NULL DEFAULT FALSE,

    kiralayan_onay_tarihi DATETIME NULL,

    kiraya_veren_onay_tarihi DATETIME NULL,

    kod_dogrulandi BOOLEAN NOT NULL DEFAULT FALSE,

    urun_durumu ENUM(
        'HASARSIZ',
        'HASARLI',
        'INCELEME_GEREKLI'
    ) NULL,

    aciklama VARCHAR(1000) NULL,

    durum ENUM(
        'BEKLIYOR',
        'TAMAMLANDI',
        'INCELEMEDE'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    tamamlanma_tarihi DATETIME NULL,

    FOREIGN KEY (kiralama_islem_id)
        REFERENCES kiralama_islemleri(id),

    UNIQUE (kiralama_islem_id, teslimat_turu),

    CHECK (
        durum <> 'TAMAMLANDI'
        OR (
            kiralayan_onay = TRUE
            AND kiraya_veren_onay = TRUE
            AND kod_dogrulandi = TRUE
            AND tamamlanma_tarihi IS NOT NULL
        )
    )

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kiralama_teslimat_fotograflari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    teslimat_id BIGINT NOT NULL,

    yukleyen_id INT NOT NULL,

    dosya_yolu VARCHAR(500) NOT NULL,

    dosya_formati ENUM(
        'JPG',
        'PNG',
        'WEBP'
    ) NOT NULL,

    dosya_boyutu BIGINT UNSIGNED NOT NULL,

    aciklama VARCHAR(255) NULL,

    yukleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (teslimat_id)
        REFERENCES kiralama_teslimatlari(id),

    FOREIGN KEY (yukleyen_id)
        REFERENCES kullanicilar(id),

    CHECK (dosya_boyutu BETWEEN 1 AND 5000000),

    INDEX idx_teslimat_fotograf
        (teslimat_id, yukleyen_id)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kiralama_gecikme_cezalari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kiralama_islem_id BIGINT NOT NULL,

    gecikme_gun_sayisi INT NOT NULL,

    gunluk_ceza DECIMAL(12,2) NOT NULL,

    toplam_ceza DECIMAL(12,2) NOT NULL,

    depozitodan_kesilen DECIMAL(12,2)
        NOT NULL DEFAULT 0.00,

    borc_tutari DECIMAL(12,2)
        NOT NULL DEFAULT 0.00,

    durum ENUM(
        'BEKLIYOR',
        'TAHSIL_EDILDI',
        'BORCLANDIRILDI',
        'INCELEMEDE',
        'IPTAL_EDILDI'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    sonuclanma_tarihi DATETIME NULL,

    FOREIGN KEY (kiralama_islem_id)
        REFERENCES kiralama_islemleri(id),

    UNIQUE (kiralama_islem_id),

    CHECK (gecikme_gun_sayisi > 0),

    CHECK (gunluk_ceza > 0),

    CHECK (
        toplam_ceza = gecikme_gun_sayisi * gunluk_ceza
    ),

    CHECK (depozitodan_kesilen >= 0),

    CHECK (borc_tutari >= 0),

    CHECK (
        depozitodan_kesilen + borc_tutari <= toplam_ceza
    )

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kiralama_hasar_kayitlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kiralama_islem_id BIGINT NOT NULL,

    bildiren_id INT NOT NULL,

    hasar_aciklamasi VARCHAR(1000) NOT NULL,

    talep_edilen_tutar DECIMAL(12,2) NOT NULL,

    onaylanan_tutar DECIMAL(12,2) NULL,

    depozitodan_kesilen DECIMAL(12,2)
        NOT NULL DEFAULT 0.00,

    borc_tutari DECIMAL(12,2)
        NOT NULL DEFAULT 0.00,

    kiralayan_onay BOOLEAN NOT NULL DEFAULT FALSE,

    kiraya_veren_onay BOOLEAN NOT NULL DEFAULT FALSE,

    durum ENUM(
        'BEKLIYOR',
        'ANLASMA_SAGLANDI',
        'ANLASMAZLIK',
        'ADMIN_INCELEMESINDE',
        'SONUCLANDI',
        'REDDEDILDI'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    karar_veren_admin_id INT NULL,

    karar_aciklamasi VARCHAR(1000) NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    sonuclanma_tarihi DATETIME NULL,

    FOREIGN KEY (kiralama_islem_id)
        REFERENCES kiralama_islemleri(id),

    FOREIGN KEY (bildiren_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (karar_veren_admin_id)
        REFERENCES kullanicilar(id),

    UNIQUE (kiralama_islem_id),

    CHECK (talep_edilen_tutar > 0),

    CHECK (onaylanan_tutar >= 0),

    CHECK (depozitodan_kesilen >= 0),

    CHECK (borc_tutari >= 0),

    CHECK (
        (onaylanan_tutar IS NULL
            AND depozitodan_kesilen = 0
            AND borc_tutari = 0)
        OR
        (onaylanan_tutar IS NOT NULL
            AND depozitodan_kesilen + borc_tutari
                <= onaylanan_tutar)
    ),

    INDEX idx_kiralama_hasar_durum (durum)

) ENGINE=InnoDB;