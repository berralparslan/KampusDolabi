USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS kullanici_kampusleri (
    kullanici_id INT NOT NULL,
    kampus_id INT NOT NULL,

    ana_kampus BOOLEAN NOT NULL DEFAULT FALSE,

    eklenme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    ana_kampus_kullanici_id INT
        GENERATED ALWAYS AS (
            CASE
                WHEN ana_kampus = TRUE
                THEN kullanici_id
                ELSE NULL
            END
        ) STORED,

    PRIMARY KEY (kullanici_id, kampus_id),

    UNIQUE (ana_kampus_kullanici_id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (kampus_id)
        REFERENCES kampusler(id),

    CHECK (ana_kampus IN (0, 1))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bulusma_noktalari (
    id INT AUTO_INCREMENT PRIMARY KEY,

    kampus_id INT NOT NULL,

    ad VARCHAR(150) NOT NULL,

    aciklama VARCHAR(255) NULL,

    enlem DECIMAL(9,6) NOT NULL,

    boylam DECIMAL(9,6) NOT NULL,

    aktif BOOLEAN NOT NULL DEFAULT TRUE,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    UNIQUE (kampus_id, ad),

    FOREIGN KEY (kampus_id)
        REFERENCES kampusler(id),

    CHECK (enlem BETWEEN -90 AND 90),

    CHECK (boylam BETWEEN -180 AND 180)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bulusma_noktasi_onerileri (
    id INT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    kampus_id INT NOT NULL,

    ad VARCHAR(150) NOT NULL,

    aciklama VARCHAR(255) NOT NULL,

    enlem DECIMAL(9,6) NOT NULL,

    boylam DECIMAL(9,6) NOT NULL,

    durum ENUM(
        'BEKLIYOR',
        'ONAYLANDI',
        'REDDEDILDI'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    inceleyen_admin_id INT NULL,

    inceleme_aciklamasi VARCHAR(255) NULL,

    onaylanan_nokta_id INT NULL UNIQUE,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    inceleme_tarihi DATETIME NULL,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (kampus_id)
        REFERENCES kampusler(id),

    FOREIGN KEY (inceleyen_admin_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (onaylanan_nokta_id)
        REFERENCES bulusma_noktalari(id),

    CHECK (enlem BETWEEN -90 AND 90),

    CHECK (boylam BETWEEN -180 AND 180),

    CHECK (
        (durum = 'ONAYLANDI'
            AND onaylanan_nokta_id IS NOT NULL)
        OR
        (durum <> 'ONAYLANDI'
            AND onaylanan_nokta_id IS NULL)
    )
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kullanici_bulusma_tercihleri (
    kullanici_id INT NOT NULL,

    bulusma_noktasi_id INT NOT NULL,

    eklenme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (
        kullanici_id,
        bulusma_noktasi_id
    ),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (bulusma_noktasi_id)
        REFERENCES bulusma_noktalari(id)
) ENGINE=InnoDB;


CREATE TABLE IF NOT EXISTS kullanici_musaitlikleri (
    id INT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    baslangic_zamani DATETIME NOT NULL,

    bitis_zamani DATETIME NOT NULL,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    CHECK (bitis_zamani > baslangic_zamani),

    INDEX idx_musaitlik_kullanici_zaman
        (kullanici_id, baslangic_zamani)
) ENGINE=InnoDB;