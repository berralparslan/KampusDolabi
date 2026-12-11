USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS ilan_yorumlari (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ilan_id INT NOT NULL,
    kullanici_id INT NOT NULL,

    ust_yorum_id INT NULL,

    yorum VARCHAR(500) NOT NULL,

    sabitlendi BOOLEAN NOT NULL DEFAULT FALSE,
    gizlendi BOOLEAN NOT NULL DEFAULT FALSE,
    silindi BOOLEAN NOT NULL DEFAULT FALSE,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    duzenleme_tarihi DATETIME NULL,

    UNIQUE (id, ilan_id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (ust_yorum_id, ilan_id)
        REFERENCES ilan_yorumlari(id, ilan_id),

    CHECK (CHAR_LENGTH(TRIM(yorum)) > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reels_yorumlari (
    id INT AUTO_INCREMENT PRIMARY KEY,
    reels_id INT NOT NULL,
    kullanici_id INT NOT NULL,

    ust_yorum_id INT NULL,

    yorum VARCHAR(500) NOT NULL,

    sabitlendi BOOLEAN NOT NULL DEFAULT FALSE,
    gizlendi BOOLEAN NOT NULL DEFAULT FALSE,
    silindi BOOLEAN NOT NULL DEFAULT FALSE,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    duzenleme_tarihi DATETIME NULL,

    UNIQUE (id, reels_id),

    FOREIGN KEY (reels_id)
        REFERENCES reels(id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (ust_yorum_id, reels_id)
        REFERENCES reels_yorumlari(id, reels_id),

    CHECK (CHAR_LENGTH(TRIM(yorum)) > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ilan_yorum_begenileri (
    yorum_id INT NOT NULL,
    kullanici_id INT NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (yorum_id, kullanici_id),

    FOREIGN KEY (yorum_id)
        REFERENCES ilan_yorumlari(id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reels_yorum_begenileri (
    yorum_id INT NOT NULL,
    kullanici_id INT NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (yorum_id, kullanici_id),

    FOREIGN KEY (yorum_id)
        REFERENCES reels_yorumlari(id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ilan_yorum_etiketleri (
    yorum_id INT NOT NULL,
    etiketlenen_kullanici_id INT NOT NULL,

    PRIMARY KEY (yorum_id, etiketlenen_kullanici_id),

    FOREIGN KEY (yorum_id)
        REFERENCES ilan_yorumlari(id),

    FOREIGN KEY (etiketlenen_kullanici_id)
        REFERENCES kullanicilar(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reels_yorum_etiketleri (
    yorum_id INT NOT NULL,
    etiketlenen_kullanici_id INT NOT NULL,

    PRIMARY KEY (yorum_id, etiketlenen_kullanici_id),

    FOREIGN KEY (yorum_id)
        REFERENCES reels_yorumlari(id),

    FOREIGN KEY (etiketlenen_kullanici_id)
        REFERENCES kullanicilar(id)
) ENGINE=InnoDB;

ALTER TABLE ilanlar
ADD COLUMN yorumlar_acik BOOLEAN NOT NULL DEFAULT TRUE;