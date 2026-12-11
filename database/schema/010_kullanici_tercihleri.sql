USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS beden_tercihleri (
    kullanici_id INT PRIMARY KEY,

    ust_beden VARCHAR(20) NULL,
    alt_beden VARCHAR(20) NULL,
    ayakkabi_bedeni DECIMAL(4,1) NULL,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    CHECK (ayakkabi_bedeni > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS stiller (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ad VARCHAR(100) NOT NULL UNIQUE,
    aktif BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kullanici_stilleri (
    kullanici_id INT NOT NULL,
    stil_id INT NOT NULL,

    PRIMARY KEY (kullanici_id, stil_id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (stil_id)
        REFERENCES stiller(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS renkler (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ad VARCHAR(50) NOT NULL UNIQUE,
    hex_kodu CHAR(7) NOT NULL,
    aktif BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kullanici_renkleri (
    kullanici_id INT NOT NULL,
    renk_id INT NOT NULL,

    PRIMARY KEY (kullanici_id, renk_id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (renk_id)
        REFERENCES renkler(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS butce_tercihleri (
    kullanici_id INT PRIMARY KEY,

    minimum_butce DECIMAL(10,2) NULL,
    maksimum_butce DECIMAL(10,2) NULL,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    CHECK (minimum_butce >= 0),
    CHECK (maksimum_butce >= 0),
    CHECK (maksimum_butce >= minimum_butce)
) ENGINE=InnoDB;

INSERT INTO stiller (ad)
VALUES
    ('Casual'),
    ('Streetwear'),
    ('Vintage'),
    ('Minimalist'),
    ('Oversize'),
    ('Sportif'),
    ('Klasik'),
    ('Bohem'),
    ('Old Money'),
    ('Y2K'),
    ('Grunge'),
    ('Preppy'),
    ('Elegant'),
    ('Retro'),
    ('Basic')
ON DUPLICATE KEY UPDATE ad = stiller.ad;

INSERT INTO renkler (ad, hex_kodu)
VALUES
    ('Siyah', '#000000'),
    ('Beyaz', '#FFFFFF'),
    ('Gri', '#808080'),
    ('Bej', '#F5F5DC'),
    ('Krem', '#FFFDD0'),
    ('Vizon', '#8A756A'),
    ('Kahverengi', '#964B00'),
    ('Kirmizi', '#FF0000'),
    ('Bordo', '#800020'),
    ('Pembe', '#FFC0CB'),
    ('Mor', '#800080'),
    ('Lila', '#C8A2C8'),
    ('Mavi', '#0000FF'),
    ('Lacivert', '#000080'),
    ('Yesil', '#008000'),
    ('Haki', '#6B8E23'),
    ('Sari', '#FFFF00'),
    ('Turuncu', '#FFA500'),
    ('Turkuaz', '#40E0D0'),
    ('Kiremit', '#9C4F35')
ON DUPLICATE KEY UPDATE ad = renkler.ad;