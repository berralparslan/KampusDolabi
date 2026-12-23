USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS ilan_favorileri (
    kullanici_id INT NOT NULL,
    ilan_id INT NOT NULL,

    eklenme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (kullanici_id, ilan_id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reels_favorileri (
    kullanici_id INT NOT NULL,
    reels_id INT NOT NULL,

    eklenme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (kullanici_id, reels_id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (reels_id)
        REFERENCES reels(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS favori_koleksiyonlari (
    id INT AUTO_INCREMENT PRIMARY KEY,
    kullanici_id INT NOT NULL,

    ad VARCHAR(100) NOT NULL,
    aciklama VARCHAR(255) NULL,

    gizli BOOLEAN NOT NULL DEFAULT TRUE,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE (kullanici_id, ad),
    UNIQUE (id, kullanici_id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS koleksiyon_ilanlari (
    koleksiyon_id INT NOT NULL,
    kullanici_id INT NOT NULL,
    ilan_id INT NOT NULL,

    eklenme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (koleksiyon_id, ilan_id),

    FOREIGN KEY (koleksiyon_id, kullanici_id)
        REFERENCES favori_koleksiyonlari(id, kullanici_id)
        ON DELETE CASCADE,

    FOREIGN KEY (kullanici_id, ilan_id)
        REFERENCES ilan_favorileri(kullanici_id, ilan_id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS koleksiyon_reelsleri (
    koleksiyon_id INT NOT NULL,
    kullanici_id INT NOT NULL,
    reels_id INT NOT NULL,

    eklenme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (koleksiyon_id, reels_id),

    FOREIGN KEY (koleksiyon_id, kullanici_id)
        REFERENCES favori_koleksiyonlari(id, kullanici_id)
        ON DELETE CASCADE,

    FOREIGN KEY (kullanici_id, reels_id)
        REFERENCES reels_favorileri(kullanici_id, reels_id)
        ON DELETE CASCADE
) ENGINE=InnoDB;