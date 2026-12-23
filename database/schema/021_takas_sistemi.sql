USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS takas_teklifleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    teklif_eden_id INT NOT NULL,

    teklif_alan_id INT NOT NULL,

    mesaj VARCHAR(500) NULL,

    durum ENUM(
        'BEKLIYOR',
        'KARSI_TEKLIF',
        'KABUL_EDILDI',
        'REDDEDILDI',
        'IPTAL_EDILDI',
        'SURESI_DOLDU'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    son_gecerlilik_tarihi DATETIME NOT NULL,

    kabul_tarihi DATETIME NULL,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (teklif_eden_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (teklif_alan_id)
        REFERENCES kullanicilar(id),

    CHECK (teklif_eden_id <> teklif_alan_id),

    INDEX idx_takas_gonderen
        (teklif_eden_id, durum),

    INDEX idx_takas_alan
        (teklif_alan_id, durum)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS takas_teklif_urunleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    takas_teklif_id BIGINT NOT NULL,

    ilan_id INT NOT NULL,

    taraf ENUM(
        'TEKLIF_EDEN',
        'TEKLIF_ALAN'
    ) NOT NULL,

    tahmini_deger DECIMAL(12,2) NOT NULL,

    eklenme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (takas_teklif_id)
        REFERENCES takas_teklifleri(id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilan_takas(ilan_id),

    UNIQUE (takas_teklif_id, ilan_id),

    CHECK (tahmini_deger > 0),

    INDEX idx_takas_teklif_taraf
        (takas_teklif_id, taraf)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS takas_karsi_teklifleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    takas_teklif_id BIGINT NOT NULL,

    gonderen_id INT NOT NULL,

    para_farki DECIMAL(12,2) NOT NULL DEFAULT 0.00,

    para_farki_odeyen_id INT NULL,

    mesaj VARCHAR(500) NULL,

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

    FOREIGN KEY (takas_teklif_id)
        REFERENCES takas_teklifleri(id),

    FOREIGN KEY (gonderen_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (para_farki_odeyen_id)
        REFERENCES kullanicilar(id),

    CHECK (
        (para_farki = 0 AND para_farki_odeyen_id IS NULL)
        OR
        (para_farki > 0 AND para_farki_odeyen_id IS NOT NULL)
    ),

    INDEX idx_takas_karsi_teklif
        (takas_teklif_id, durum)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS takas_karsi_teklif_urunleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    karsi_teklif_id BIGINT NOT NULL,

    ilan_id INT NOT NULL,

    taraf ENUM(
        'TEKLIF_EDEN',
        'TEKLIF_ALAN'
    ) NOT NULL,

    tahmini_deger DECIMAL(12,2) NOT NULL,

    FOREIGN KEY (karsi_teklif_id)
        REFERENCES takas_karsi_teklifleri(id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilan_takas(ilan_id),

    UNIQUE (karsi_teklif_id, ilan_id),

    CHECK (tahmini_deger > 0)

) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS takas_islemleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    takas_teklif_id BIGINT NOT NULL,

    kabul_edilen_karsi_teklif_id BIGINT NULL,

    para_farki DECIMAL(12,2) NOT NULL DEFAULT 0.00,

    para_farki_odeyen_id INT NULL,

    durum ENUM(
        'ODEME_BEKLIYOR',
        'BULUSMA_BEKLIYOR',
        'TESLIMAT_BEKLIYOR',
        'TAMAMLANDI',
        'IPTAL_EDILDI',
        'INCELEMEDE',
        'IADE_EDILDI',
        'SURESI_DOLDU'
    ) NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    odeme_son_tarihi DATETIME NULL,

    odeme_tarihi DATETIME NULL,

    tamamlanma_tarihi DATETIME NULL,

    iptal_tarihi DATETIME NULL,

    iptal_nedeni VARCHAR(255) NULL,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (takas_teklif_id)
        REFERENCES takas_teklifleri(id),

    FOREIGN KEY (kabul_edilen_karsi_teklif_id)
        REFERENCES takas_karsi_teklifleri(id),

    FOREIGN KEY (para_farki_odeyen_id)
        REFERENCES kullanicilar(id),

    UNIQUE (takas_teklif_id),

    CHECK (
        (para_farki = 0 AND para_farki_odeyen_id IS NULL)
        OR
        (para_farki > 0 AND para_farki_odeyen_id IS NOT NULL)
    ),

    INDEX idx_takas_islem_durum (durum)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS takas_urunleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    takas_islem_id BIGINT NOT NULL,

    ilan_id INT NOT NULL,

    eski_sahip_id INT NOT NULL,

    yeni_sahip_id INT NOT NULL,

    urun_basligi VARCHAR(100) NOT NULL,

    tahmini_deger DECIMAL(12,2) NOT NULL,

    FOREIGN KEY (takas_islem_id)
        REFERENCES takas_islemleri(id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    FOREIGN KEY (eski_sahip_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (yeni_sahip_id)
        REFERENCES kullanicilar(id),

    UNIQUE (takas_islem_id, ilan_id),

    CHECK (eski_sahip_id <> yeni_sahip_id),

    CHECK (tahmini_deger > 0)

) ENGINE=InnoDB;

ALTER TABLE takas_teklifleri

    ADD COLUMN para_farki
        DECIMAL(12,2) NOT NULL DEFAULT 0.00,

    ADD COLUMN para_farki_odeyen_id INT NULL,

    ADD FOREIGN KEY (para_farki_odeyen_id)
        REFERENCES kullanicilar(id),

    ADD CHECK (
        (para_farki = 0 AND para_farki_odeyen_id IS NULL)
        OR
        (para_farki > 0 AND para_farki_odeyen_id IS NOT NULL)
    );

    CREATE TABLE IF NOT EXISTS takas_odemeleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    takas_islem_id BIGINT NOT NULL,

    guvenceli_odeme_id BIGINT NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (takas_islem_id)
        REFERENCES takas_islemleri(id),

    FOREIGN KEY (guvenceli_odeme_id)
        REFERENCES guvenceli_odemeler(id),

    UNIQUE (takas_islem_id),

    UNIQUE (guvenceli_odeme_id)

) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS urun_sahipligi_gecmisi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    takas_urun_id BIGINT NOT NULL,

    eski_ilan_id INT NOT NULL,

    yeni_ilan_id INT NOT NULL,

    eski_sahip_id INT NOT NULL,

    yeni_sahip_id INT NOT NULL,

    aktarim_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (takas_urun_id)
        REFERENCES takas_urunleri(id),

    FOREIGN KEY (eski_ilan_id)
        REFERENCES ilanlar(id),

    FOREIGN KEY (yeni_ilan_id)
        REFERENCES ilanlar(id),

    FOREIGN KEY (eski_sahip_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (yeni_sahip_id)
        REFERENCES kullanicilar(id),

    UNIQUE (takas_urun_id),

    UNIQUE (yeni_ilan_id),

    CHECK (eski_sahip_id <> yeni_sahip_id),

    CHECK (eski_ilan_id <> yeni_ilan_id)

) ENGINE=InnoDB;