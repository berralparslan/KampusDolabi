USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS giris_guvenligi (
    kullanici_id INT PRIMARY KEY,

    hatali_giris_sayisi INT NOT NULL DEFAULT 0,

    son_hatali_giris DATETIME NULL,

    kilit_bitis_tarihi DATETIME NULL,

    son_basarili_giris DATETIME NULL,

    CHECK (hatali_giris_sayisi >= 0),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS oturumlar (
    id INT AUTO_INCREMENT PRIMARY KEY,
    kullanici_id INT NOT NULL,

    token_hash CHAR(64) NOT NULL UNIQUE,

    beni_hatirla BOOLEAN NOT NULL DEFAULT FALSE,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    son_erisim_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    son_gecerlilik_tarihi DATETIME NOT NULL,

    iptal_edildi BOOLEAN NOT NULL DEFAULT FALSE,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    INDEX idx_oturum_kullanici (kullanici_id)
) ENGINE=InnoDB;