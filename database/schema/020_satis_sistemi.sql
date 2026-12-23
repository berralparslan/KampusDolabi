USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS alisveris_sepetleri (
    id INT AUTO_INCREMENT PRIMARY KEY,

    alici_id INT NOT NULL,

    satici_id INT NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (alici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (satici_id)
        REFERENCES kullanicilar(id),

    UNIQUE (alici_id, satici_id),

    CHECK (alici_id <> satici_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sepet_urunleri (
    sepet_id INT NOT NULL,

    ilan_id INT NOT NULL,

    eklenme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (sepet_id, ilan_id),

    FOREIGN KEY (sepet_id)
        REFERENCES alisveris_sepetleri(id)
        ON DELETE CASCADE,

    FOREIGN KEY (ilan_id)
        REFERENCES ilan_satis(ilan_id)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS fiyat_teklifleri (
    id INT AUTO_INCREMENT PRIMARY KEY,

    ilan_id INT NOT NULL,

    alici_id INT NOT NULL,

    satici_id INT NOT NULL,

    teklif_tutari DECIMAL(12,2) NOT NULL,

    durum ENUM(
        'BEKLIYOR',
        'KARSI_TEKLIF',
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
        REFERENCES ilan_satis(ilan_id),

    FOREIGN KEY (alici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (satici_id)
        REFERENCES kullanicilar(id),

    CHECK (teklif_tutari > 0),

    CHECK (alici_id <> satici_id),

    INDEX idx_teklif_ilan_durum
        (ilan_id, durum)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS karsi_teklifler (
    id INT AUTO_INCREMENT PRIMARY KEY,

    fiyat_teklif_id INT NOT NULL,

    gonderen_id INT NOT NULL,

    teklif_tutari DECIMAL(12,2) NOT NULL,

    durum ENUM(
        'BEKLIYOR',
        'KABUL_EDILDI',
        'REDDEDILDI',
        'IPTAL_EDILDI',
        'SURESI_DOLDU',
        'YENILENDI'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    son_gecerlilik_tarihi DATETIME NOT NULL,

    cevap_tarihi DATETIME NULL,

    FOREIGN KEY (fiyat_teklif_id)
        REFERENCES fiyat_teklifleri(id),

    FOREIGN KEY (gonderen_id)
        REFERENCES kullanicilar(id),

    CHECK (teklif_tutari > 0),

    INDEX idx_karsi_teklif
        (fiyat_teklif_id, olusturma_tarihi)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS satis_siparisleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    alici_id INT NOT NULL,

    satici_id INT NOT NULL,

    toplam_tutar DECIMAL(12,2) NOT NULL,

    durum ENUM(
        'ODEME_BEKLIYOR',
        'ODEME_ALINDI',
        'BULUSMA_BEKLIYOR',
        'TESLIMAT_BEKLIYOR',
        'TAMAMLANDI',
        'IPTAL_EDILDI',
        'INCELEMEDE',
        'IADE_EDILDI',
        'SURESI_DOLDU'
    ) NOT NULL DEFAULT 'ODEME_BEKLIYOR',

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    odeme_son_tarihi DATETIME NOT NULL,

    odeme_tarihi DATETIME NULL,

    tamamlanma_tarihi DATETIME NULL,

    iptal_tarihi DATETIME NULL,

    iptal_nedeni VARCHAR(255) NULL,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (alici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (satici_id)
        REFERENCES kullanicilar(id),

    CHECK (toplam_tutar > 0),

    CHECK (alici_id <> satici_id),

    INDEX idx_siparis_alici (alici_id, durum),

    INDEX idx_siparis_satici (satici_id, durum)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS siparis_urunleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    siparis_id BIGINT NOT NULL,

    ilan_id INT NOT NULL,

    fiyat_teklif_id INT NULL,

    urun_basligi VARCHAR(100) NOT NULL,

    satis_fiyati DECIMAL(12,2) NOT NULL,

    FOREIGN KEY (siparis_id)
        REFERENCES satis_siparisleri(id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    FOREIGN KEY (fiyat_teklif_id)
        REFERENCES fiyat_teklifleri(id),

    UNIQUE (siparis_id, ilan_id),

    UNIQUE (fiyat_teklif_id),

    CHECK (satis_fiyati > 0)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS satis_odemeleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    siparis_id BIGINT NOT NULL,

    guvenceli_odeme_id BIGINT NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (siparis_id)
        REFERENCES satis_siparisleri(id),

    FOREIGN KEY (guvenceli_odeme_id)
        REFERENCES guvenceli_odemeler(id),

    UNIQUE (siparis_id),

    UNIQUE (guvenceli_odeme_id)

) ENGINE=InnoDB;