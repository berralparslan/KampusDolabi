USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS ilan_fotograflari (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ilan_id INT NOT NULL,

    dosya_yolu VARCHAR(500) NOT NULL,
    dosya_formati ENUM('JPG', 'PNG', 'WEBP') NOT NULL,
    dosya_boyutu BIGINT UNSIGNED NOT NULL,

    sira INT NOT NULL,
    kapak_fotografi BOOLEAN NOT NULL DEFAULT FALSE,
kusur_fotografi BOOLEAN NOT NULL DEFAULT FALSE,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

        kapak_ilan_id INT GENERATED ALWAYS AS (
    CASE WHEN kapak_fotografi = TRUE
        THEN ilan_id ELSE NULL END
) STORED,

UNIQUE (kapak_ilan_id),

    UNIQUE (ilan_id, sira),

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    CHECK (sira BETWEEN 1 AND 8),
    CHECK (dosya_boyutu BETWEEN 1 AND 5000000)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reels (
    id INT AUTO_INCREMENT PRIMARY KEY,
    kullanici_id INT NOT NULL,
    ilan_id INT NULL,

    dosya_yolu VARCHAR(500) NOT NULL,
    kapak_yolu VARCHAR(500) NULL,

    dosya_formati ENUM('MP4') NOT NULL DEFAULT 'MP4',
    dosya_boyutu BIGINT UNSIGNED NOT NULL,
    sure_saniye DECIMAL(5,2) NOT NULL,

    aciklama VARCHAR(500) NULL,
    ilan_video_sirasi INT NULL,

    yorumlar_acik BOOLEAN NOT NULL DEFAULT TRUE,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,

    goruntulenme_sayisi INT UNSIGNED
        NOT NULL DEFAULT 0,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    UNIQUE (ilan_id, ilan_video_sirasi),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    CHECK (sure_saniye BETWEEN 5 AND 60),
    CHECK (dosya_boyutu BETWEEN 1 AND 30000000),

    CHECK (
        (ilan_id IS NULL AND ilan_video_sirasi IS NULL)
        OR
        (ilan_id IS NOT NULL
         AND ilan_video_sirasi IS NOT NULL
         AND ilan_video_sirasi BETWEEN 1 AND 3)
    )
) ENGINE=InnoDB;