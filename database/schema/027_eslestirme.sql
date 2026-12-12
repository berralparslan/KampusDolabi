USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS urun_oneri_agirliklari (
    id INT AUTO_INCREMENT PRIMARY KEY,

    beden_agirligi INT NOT NULL DEFAULT 25,

    stil_agirligi INT NOT NULL DEFAULT 20,

    kategori_agirligi INT NOT NULL DEFAULT 15,

    konum_agirligi INT NOT NULL DEFAULT 15,

    renk_agirligi INT NOT NULL DEFAULT 10,

    butce_agirligi INT NOT NULL DEFAULT 10,

    islem_turu_agirligi INT NOT NULL DEFAULT 5,

    guncelleyen_admin_id INT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (guncelleyen_admin_id)
        REFERENCES kullanicilar(id),

    CHECK (beden_agirligi BETWEEN 0 AND 100),
    CHECK (stil_agirligi BETWEEN 0 AND 100),
    CHECK (kategori_agirligi BETWEEN 0 AND 100),
    CHECK (konum_agirligi BETWEEN 0 AND 100),
    CHECK (renk_agirligi BETWEEN 0 AND 100),
    CHECK (butce_agirligi BETWEEN 0 AND 100),
    CHECK (islem_turu_agirligi BETWEEN 0 AND 100),

    CHECK (
        beden_agirligi +
        stil_agirligi +
        kategori_agirligi +
        konum_agirligi +
        renk_agirligi +
        butce_agirligi +
        islem_turu_agirligi = 100
    )

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS takas_eslestirme_agirliklari (
    id INT AUTO_INCREMENT PRIMARY KEY,

    konum_agirligi INT NOT NULL DEFAULT 30,

    beden_agirligi INT NOT NULL DEFAULT 20,

    stil_agirligi INT NOT NULL DEFAULT 20,

    kategori_agirligi INT NOT NULL DEFAULT 15,

    deger_agirligi INT NOT NULL DEFAULT 10,

    guven_agirligi INT NOT NULL DEFAULT 5,

    guncelleyen_admin_id INT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (guncelleyen_admin_id)
        REFERENCES kullanicilar(id),

    CHECK (konum_agirligi BETWEEN 0 AND 100),
    CHECK (beden_agirligi BETWEEN 0 AND 100),
    CHECK (stil_agirligi BETWEEN 0 AND 100),
    CHECK (kategori_agirligi BETWEEN 0 AND 100),
    CHECK (deger_agirligi BETWEEN 0 AND 100),
    CHECK (guven_agirligi BETWEEN 0 AND 100),

    CHECK (
        konum_agirligi +
        beden_agirligi +
        stil_agirligi +
        kategori_agirligi +
        deger_agirligi +
        guven_agirligi = 100
    )

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ogrenilen_kullanici_tercihleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    tercih_turu ENUM(
        'STIL',
        'KATEGORI',
        'RENK',
        'BEDEN',
        'MARKA',
        'ISLEM_TURU'
    ) NOT NULL,

    tercih_degeri VARCHAR(150) NOT NULL,

    ilgi_puani DECIMAL(10,4) NOT NULL DEFAULT 0,

    etkilesim_sayisi INT UNSIGNED NOT NULL DEFAULT 0,

    son_etkilesim_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    UNIQUE (
        kullanici_id,
        tercih_turu,
        tercih_degeri
    ),

    INDEX idx_ogrenilen_tercih
        (kullanici_id, tercih_turu, ilgi_puani)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS urun_onerileri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    ilan_id INT NOT NULL,

    algoritma_ayar_id INT NOT NULL,

    uyum_puani DECIMAL(5,2) NOT NULL,

    puan_detaylari JSON NULL,

    oneri_nedeni VARCHAR(500) NULL,

    gosterildi BOOLEAN NOT NULL DEFAULT FALSE,

    tiklandi BOOLEAN NOT NULL DEFAULT FALSE,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    son_gecerlilik_tarihi DATETIME NOT NULL,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    FOREIGN KEY (algoritma_ayar_id)
        REFERENCES urun_oneri_agirliklari(id),

    UNIQUE (kullanici_id, ilan_id),

    CHECK (uyum_puani BETWEEN 0 AND 100),

    CHECK (
        son_gecerlilik_tarihi > olusturma_tarihi
    ),

    INDEX idx_urun_oneri_puani
        (kullanici_id, uyum_puani),

    INDEX idx_urun_oneri_gecerlilik
        (son_gecerlilik_tarihi)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS takas_eslesmeleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    kendi_ilan_id INT NOT NULL,

    eslesen_ilan_id INT NOT NULL,

    algoritma_ayar_id INT NOT NULL,

    uyum_puani DECIMAL(5,2) NOT NULL,

    puan_detaylari JSON NULL,

    eslesme_nedeni VARCHAR(500) NULL,

    tahmini_para_farki DECIMAL(12,2)
        NOT NULL DEFAULT 0.00,

    bildirim_gonderildi BOOLEAN NOT NULL DEFAULT FALSE,

    gosterildi BOOLEAN NOT NULL DEFAULT FALSE,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    son_gecerlilik_tarihi DATETIME NOT NULL,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (kendi_ilan_id)
        REFERENCES ilan_takas(ilan_id),

    FOREIGN KEY (eslesen_ilan_id)
        REFERENCES ilan_takas(ilan_id),

    FOREIGN KEY (algoritma_ayar_id)
        REFERENCES takas_eslestirme_agirliklari(id),

    UNIQUE (
        kullanici_id,
        kendi_ilan_id,
        eslesen_ilan_id
    ),

    CHECK (kendi_ilan_id <> eslesen_ilan_id),

    CHECK (uyum_puani BETWEEN 0 AND 100),

    CHECK (tahmini_para_farki >= 0),

    CHECK (
        son_gecerlilik_tarihi > olusturma_tarihi
    ),

    INDEX idx_takas_eslesme_puani
        (kullanici_id, uyum_puani),

    INDEX idx_takas_eslesme_gecerlilik
        (son_gecerlilik_tarihi)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS urun_oneri_gecmisi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    ilan_id INT NOT NULL,

    algoritma_ayar_id INT NOT NULL,

    uyum_puani DECIMAL(5,2) NOT NULL,

    tiklandi BOOLEAN NOT NULL DEFAULT FALSE,

    gosterilme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    FOREIGN KEY (algoritma_ayar_id)
        REFERENCES urun_oneri_agirliklari(id),

    CHECK (uyum_puani BETWEEN 0 AND 100),

    INDEX idx_urun_oneri_gecmisi
        (kullanici_id, gosterilme_tarihi)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS oneri_sifirlama_kayitlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    sifirlama_turu ENUM(
        'OGRENILEN_TERCIHLER',
        'ONERI_GECMISI',
        'TUM_ONERILER'
    ) NOT NULL,

    sifirlama_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    INDEX idx_oneri_sifirlama
        (kullanici_id, sifirlama_tarihi)

) ENGINE=InnoDB;

INSERT INTO urun_oneri_agirliklari (id)
VALUES (1)
ON DUPLICATE KEY UPDATE
    id = urun_oneri_agirliklari.id;

INSERT INTO takas_eslestirme_agirliklari (id)
VALUES (1)
ON DUPLICATE KEY UPDATE
    id = takas_eslestirme_agirliklari.id;