USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS kullanicilar (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ad VARCHAR(100) NOT NULL,
    soyad VARCHAR(100) NOT NULL,
    kullanici_adi VARCHAR(20) NOT NULL UNIQUE,
    email VARCHAR(254) NOT NULL UNIQUE,
    sifre_hash VARCHAR(255) NOT NULL,
    rol_id INT NOT NULL,
    bolum_id INT NULL,

    email_dogrulandi BOOLEAN NOT NULL DEFAULT FALSE,

    hesap_durumu ENUM(
        'AKTIF',
        'KISITLI',
        'ASKIDA',
        'KAPALI'
    ) NOT NULL DEFAULT 'AKTIF',

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
                ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (rol_id)
        REFERENCES roller(id),

    FOREIGN KEY (bolum_id)
        REFERENCES bolumler(id)
) ENGINE=InnoDB;