USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS sanal_cuzdanlar (
    kullanici_id INT PRIMARY KEY,

    bakiye DECIMAL(12,2) NOT NULL DEFAULT 0.00,

    bloke_bakiye DECIMAL(12,2) NOT NULL DEFAULT 0.00,

    borc DECIMAL(12,2) NOT NULL DEFAULT 0.00,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    CHECK (bakiye >= 0),

    CHECK (bloke_bakiye >= 0),

    CHECK (borc >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bakiye_hareketleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    islem_turu ENUM(
        'BASLANGIC_BAKIYESI',
        'PARA_YUKLEME',
        'ODEME_BLOKE',
        'ODEME_AKTARIMI',
        'SATIS_GELIRI',
        'TAKAS_ODEMESI',
        'KIRALAMA_ODEMESI',
        'DEPOZITO_BLOKE',
        'DEPOZITO_IADE',
        'IADE',
        'GECIKME_CEZASI',
        'HASAR_BEDELI',
        'BORC_ODEMESI',
        'ADMIN_DUZELTME'
    ) NOT NULL,

    tutar DECIMAL(12,2) NOT NULL,

    onceki_bakiye DECIMAL(12,2) NOT NULL,

    sonraki_bakiye DECIMAL(12,2) NOT NULL,

    aciklama VARCHAR(255) NOT NULL,

    islem_anahtari VARCHAR(100) NOT NULL UNIQUE,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES sanal_cuzdanlar(kullanici_id),

    CHECK (tutar > 0),

    CHECK (onceki_bakiye >= 0),

    CHECK (sonraki_bakiye >= 0),

    INDEX idx_bakiye_kullanici_tarih
        (kullanici_id, olusturma_tarihi)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS guvenceli_odemeler (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    odeyen_id INT NOT NULL,

    alici_id INT NOT NULL,

    odeme_turu ENUM(
        'SATIS',
        'TAKAS_FARKI',
        'KIRALAMA',
        'DEPOZITO'
    ) NOT NULL,

    tutar DECIMAL(12,2) NOT NULL,

    durum ENUM(
        'BLOKE',
        'AKTARILDI',
        'IADE_EDILDI',
        'INCELEMEDE'
    ) NOT NULL DEFAULT 'BLOKE',

    islem_anahtari VARCHAR(100) NOT NULL UNIQUE,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    sonuclanma_tarihi DATETIME NULL,

    FOREIGN KEY (odeyen_id)
        REFERENCES sanal_cuzdanlar(kullanici_id),

    FOREIGN KEY (alici_id)
        REFERENCES sanal_cuzdanlar(kullanici_id),

    CHECK (tutar > 0),

    CHECK (odeyen_id <> alici_id),

    INDEX idx_odeme_durum (durum)
) ENGINE=InnoDB;

ALTER TABLE bakiye_hareketleri

    ADD COLUMN onceki_bloke_bakiye
        DECIMAL(12,2) NOT NULL DEFAULT 0.00,

    ADD COLUMN sonraki_bloke_bakiye
        DECIMAL(12,2) NOT NULL DEFAULT 0.00,

    ADD COLUMN onceki_borc
        DECIMAL(12,2) NOT NULL DEFAULT 0.00,

    ADD COLUMN sonraki_borc
        DECIMAL(12,2) NOT NULL DEFAULT 0.00,

    ADD COLUMN guvenceli_odeme_id BIGINT NULL,

    ADD FOREIGN KEY (guvenceli_odeme_id)
        REFERENCES guvenceli_odemeler(id),

    ADD CHECK (onceki_bloke_bakiye >= 0),

    ADD CHECK (sonraki_bloke_bakiye >= 0),

    ADD CHECK (onceki_borc >= 0),

    ADD CHECK (sonraki_borc >= 0);