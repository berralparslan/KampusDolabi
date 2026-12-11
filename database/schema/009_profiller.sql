USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS profiller (
    kullanici_id INT PRIMARY KEY,
    profil_fotografi VARCHAR(500) NULL,
    biyografi VARCHAR(200) NULL,
    boy_cm SMALLINT UNSIGNED NULL,
    kilo_kg DECIMAL(5,2) NULL,

    favoriler_gizli BOOLEAN NOT NULL DEFAULT TRUE,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id)
) ENGINE=InnoDB;