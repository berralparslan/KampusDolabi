USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS reels_izleme_gecmisi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    reels_id INT NOT NULL,

    izleme_suresi DECIMAL(7,2) NOT NULL
        DEFAULT 0.00,

    izleme_yuzdesi DECIMAL(5,2) NOT NULL
        DEFAULT 0.00,

    tekrar_izleme_sayisi INT UNSIGNED NOT NULL
        DEFAULT 0,

    erken_gecildi BOOLEAN NOT NULL DEFAULT FALSE,

    izleme_tarihi DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (reels_id)
        REFERENCES reels(id),

    CHECK (izleme_suresi >= 0),

    CHECK (izleme_yuzdesi BETWEEN 0 AND 100),

    INDEX idx_izleme_kullanici_tarih
        (kullanici_id, izleme_tarihi),

    INDEX idx_izleme_reels
        (reels_id, izleme_tarihi)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reels_etkilesimleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    reels_id INT NOT NULL,

    etkilesim_turu ENUM(
        'ILAN_TIKLAMA',
        'FAVORI_EKLEME',
        'TAKIP_ETME',
        'PAYLASMA',
        'YORUM_YAPMA'
    ) NOT NULL,

    islem_anahtari VARCHAR(150) NOT NULL UNIQUE,

    olusturma_tarihi DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (reels_id)
        REFERENCES reels(id),

    INDEX idx_etkilesim_kullanici
        (kullanici_id, olusturma_tarihi),

    INDEX idx_etkilesim_reels
        (reels_id, etkilesim_turu)
) ENGINE=InnoDB;



CREATE TABLE IF NOT EXISTS reels_ilgilenmiyorum (
    kullanici_id INT NOT NULL,

    reels_id INT NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (kullanici_id, reels_id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (reels_id)
        REFERENCES reels(id)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reels_algoritma_agirliklari (
    id INT AUTO_INCREMENT PRIMARY KEY,

    gecmis_agirligi INT NOT NULL DEFAULT 30,

    stil_agirligi INT NOT NULL DEFAULT 20,

    beden_agirligi INT NOT NULL DEFAULT 15,

    konum_agirligi INT NOT NULL DEFAULT 15,

    kategori_renk_agirligi INT NOT NULL DEFAULT 10,

    guncellik_agirligi INT NOT NULL DEFAULT 5,

    topluluk_agirligi INT NOT NULL DEFAULT 5,

    guncelleyen_admin_id INT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (guncelleyen_admin_id)
        REFERENCES kullanicilar(id),

    CHECK (gecmis_agirligi BETWEEN 0 AND 100),
    CHECK (stil_agirligi BETWEEN 0 AND 100),
    CHECK (beden_agirligi BETWEEN 0 AND 100),
    CHECK (konum_agirligi BETWEEN 0 AND 100),
    CHECK (kategori_renk_agirligi BETWEEN 0 AND 100),
    CHECK (guncellik_agirligi BETWEEN 0 AND 100),
    CHECK (topluluk_agirligi BETWEEN 0 AND 100),

    CHECK (
        gecmis_agirligi +
        stil_agirligi +
        beden_agirligi +
        konum_agirligi +
        kategori_renk_agirligi +
        guncellik_agirligi +
        topluluk_agirligi = 100
    )

) ENGINE=InnoDB;

INSERT INTO reels_algoritma_agirliklari (id)
VALUES (1)
ON DUPLICATE KEY UPDATE id = reels_algoritma_agirliklari.id;

CREATE TABLE IF NOT EXISTS reels_oneri_gecmisi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    reels_id INT NOT NULL,

    algoritma_ayar_id INT NULL,

    oneri_turu ENUM(
        'KISISELLESTIRILMIS',
        'YENI_VIDEO',
        'TAKIP_EDILEN',
        'FARKLI_ICERIK'
    ) NOT NULL,

    oneri_puani DECIMAL(10,4) NULL,

    gosterildi BOOLEAN NOT NULL DEFAULT FALSE,

    oneri_tarihi DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (reels_id)
        REFERENCES reels(id),

    FOREIGN KEY (algoritma_ayar_id)
        REFERENCES reels_algoritma_agirliklari(id),

    INDEX idx_oneri_kullanici_tarih
        (kullanici_id, oneri_tarihi),

    INDEX idx_oneri_video
        (kullanici_id, reels_id, oneri_tarihi)

) ENGINE=InnoDB;