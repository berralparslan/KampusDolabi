USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS sifre_sifirlama (
    id INT AUTO_INCREMENT PRIMARY KEY,
    kullanici_id INT NOT NULL,
    kod_hash VARCHAR(255) NOT NULL,

    deneme_sayisi INT NOT NULL DEFAULT 0,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    son_gecerlilik_tarihi DATETIME NOT NULL,

    kullanildi BOOLEAN NOT NULL DEFAULT FALSE,
    iptal_edildi BOOLEAN NOT NULL DEFAULT FALSE,

    CHECK (deneme_sayisi BETWEEN 0 AND 3),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    INDEX idx_sifre_sifirlama_kullanici (kullanici_id)
) ENGINE=InnoDB;