USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS ilan_gorsel_ozellikleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    fotograf_id INT NOT NULL,

    model_adi VARCHAR(100) NOT NULL,

    model_surumu VARCHAR(50) NOT NULL,

    vektor_boyutu INT NOT NULL,

    ozellik_vektoru BLOB NOT NULL,

    renk_vektoru JSON NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (fotograf_id)
        REFERENCES ilan_fotograflari(id)
        ON DELETE CASCADE,

    UNIQUE (fotograf_id, model_adi, model_surumu),

    CHECK (vektor_boyutu BETWEEN 1 AND 4096),

    CHECK (
        OCTET_LENGTH(ozellik_vektoru) =
        vektor_boyutu * 4
    )

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reels_gorsel_ozellikleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    reels_id INT NOT NULL,

    kare_saniyesi DECIMAL(5,2) NOT NULL,

    model_adi VARCHAR(100) NOT NULL,

    model_surumu VARCHAR(50) NOT NULL,

    vektor_boyutu INT NOT NULL,

    ozellik_vektoru BLOB NOT NULL,

    renk_vektoru JSON NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (reels_id)
        REFERENCES reels(id)
        ON DELETE CASCADE,

    UNIQUE (
        reels_id,
        kare_saniyesi,
        model_adi,
        model_surumu
    ),

    CHECK (kare_saniyesi BETWEEN 0 AND 60),

    CHECK (vektor_boyutu BETWEEN 1 AND 4096),

    CHECK (
        OCTET_LENGTH(ozellik_vektoru) =
        vektor_boyutu * 4
    )

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS gorsel_arama_gecmisi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    model_adi VARCHAR(100) NOT NULL,

    model_surumu VARCHAR(50) NOT NULL,

    vektor_boyutu INT NOT NULL,

    ozellik_vektoru BLOB NOT NULL,

    renk_vektoru JSON NULL,

    kucuk_resim_yolu VARCHAR(500) NULL,

    minimum_benzerlik DECIMAL(5,2)
        NOT NULL DEFAULT 60.00,

    arama_kapsami ENUM(
        'ORTAK_KAMPUS',
        'TUM_KAMPUSLER'
    ) NOT NULL DEFAULT 'ORTAK_KAMPUS',

    sonuc_sayisi INT UNSIGNED NOT NULL DEFAULT 0,

    arama_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    CHECK (vektor_boyutu BETWEEN 1 AND 4096),

    CHECK (
        OCTET_LENGTH(ozellik_vektoru) =
        vektor_boyutu * 4
    ),

    CHECK (minimum_benzerlik BETWEEN 0 AND 100),

    INDEX idx_gorsel_arama_kullanici
        (kullanici_id, arama_tarihi),

    INDEX idx_gorsel_arama_tarih
        (arama_tarihi)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS gorsel_arama_sonuclari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    arama_id BIGINT NOT NULL,

    ilan_id INT NULL,

    reels_id INT NULL,

    gorsel_benzerlik DECIMAL(5,2) NOT NULL,

    renk_benzerligi DECIMAL(5,2) NOT NULL,

    kategori_benzerligi DECIMAL(5,2) NOT NULL,

    toplam_benzerlik DECIMAL(5,2) NOT NULL,

    sonuc_sirasi INT NOT NULL,

    alternatif_sonuc BOOLEAN NOT NULL DEFAULT FALSE,

    tiklandi BOOLEAN NOT NULL DEFAULT FALSE,

    FOREIGN KEY (arama_id)
        REFERENCES gorsel_arama_gecmisi(id)
        ON DELETE CASCADE,

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id)
        ON DELETE CASCADE,

    FOREIGN KEY (reels_id)
        REFERENCES reels(id)
        ON DELETE CASCADE,

    CHECK (
        (ilan_id IS NOT NULL AND reels_id IS NULL)
        OR
        (ilan_id IS NULL AND reels_id IS NOT NULL)
    ),

    CHECK (gorsel_benzerlik BETWEEN 0 AND 100),

    CHECK (renk_benzerligi BETWEEN 0 AND 100),

    CHECK (kategori_benzerligi BETWEEN 0 AND 100),

    CHECK (toplam_benzerlik BETWEEN 0 AND 100),

    CHECK (sonuc_sirasi > 0),

    UNIQUE (arama_id, ilan_id),

    UNIQUE (arama_id, reels_id),

    UNIQUE (arama_id, sonuc_sirasi)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS gorsel_arama_agirliklari (
    id INT AUTO_INCREMENT PRIMARY KEY,

    gorsel_agirligi INT NOT NULL DEFAULT 60,

    renk_agirligi INT NOT NULL DEFAULT 25,

    kategori_agirligi INT NOT NULL DEFAULT 15,

    varsayilan_benzerlik_esigi DECIMAL(5,2)
        NOT NULL DEFAULT 60.00,

    guncelleyen_admin_id INT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (guncelleyen_admin_id)
        REFERENCES kullanicilar(id),

    CHECK (gorsel_agirligi BETWEEN 0 AND 100),

    CHECK (renk_agirligi BETWEEN 0 AND 100),

    CHECK (kategori_agirligi BETWEEN 0 AND 100),

    CHECK (
        gorsel_agirligi +
        renk_agirligi +
        kategori_agirligi = 100
    ),

    CHECK (
        varsayilan_benzerlik_esigi BETWEEN 0 AND 100
    )

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS gorsel_arama_tercihleri (
    kullanici_id INT PRIMARY KEY,

    gecmis_kaydet BOOLEAN NOT NULL DEFAULT FALSE,

    kucuk_resim_kaydet BOOLEAN NOT NULL DEFAULT FALSE,

    saklama_suresi_gun INT NOT NULL DEFAULT 90,

    son_gecmis_temizleme_tarihi DATETIME NULL,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    CHECK (saklama_suresi_gun BETWEEN 1 AND 90),

    CHECK (
        gecmis_kaydet = TRUE
        OR kucuk_resim_kaydet = FALSE
    )

) ENGINE=InnoDB;

INSERT INTO gorsel_arama_agirliklari (
    id,
    gorsel_agirligi,
    renk_agirligi,
    kategori_agirligi,
    varsayilan_benzerlik_esigi
)
VALUES (1, 60, 25, 15, 60.00)
ON DUPLICATE KEY UPDATE
    id = gorsel_arama_agirliklari.id;