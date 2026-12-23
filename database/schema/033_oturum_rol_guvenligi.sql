USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS admin_giris_dogrulama (

    id INT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    dogrulama_token_hash CHAR(64) NOT NULL UNIQUE,

    kod_hash VARCHAR(255) NOT NULL,

    deneme_sayisi INT NOT NULL DEFAULT 0,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    son_gecerlilik_tarihi DATETIME NOT NULL,

    kullanildi BOOLEAN NOT NULL DEFAULT FALSE,

    iptal_edildi BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT fk_admin_giris_kullanici
        FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    CONSTRAINT chk_admin_giris_deneme
        CHECK (deneme_sayisi BETWEEN 0 AND 3),

    CONSTRAINT chk_admin_giris_sure
        CHECK (
            son_gecerlilik_tarihi > olusturma_tarihi
        ),

    INDEX idx_admin_giris_kullanici (kullanici_id),

    INDEX idx_admin_giris_tarih (
        kullanici_id,
        olusturma_tarihi
    )
);
USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS admin_giris_dogrulama (

    id INT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    dogrulama_token_hash CHAR(64) NOT NULL UNIQUE,

    kod_hash VARCHAR(255) NOT NULL,

    deneme_sayisi INT NOT NULL DEFAULT 0,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    son_gecerlilik_tarihi DATETIME NOT NULL,

    kullanildi BOOLEAN NOT NULL DEFAULT FALSE,

    iptal_edildi BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT fk_admin_giris_kullanici
        FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    CONSTRAINT chk_admin_giris_deneme
        CHECK (deneme_sayisi BETWEEN 0 AND 3),

    CONSTRAINT chk_admin_giris_sure
        CHECK (
            son_gecerlilik_tarihi > olusturma_tarihi
        ),

    INDEX idx_admin_giris_kullanici (kullanici_id),

    INDEX idx_admin_giris_tarih (
        kullanici_id,
        olusturma_tarihi
    )
);
