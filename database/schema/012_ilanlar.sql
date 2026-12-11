USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS ilanlar (
    id INT AUTO_INCREMENT PRIMARY KEY,
    kullanici_id INT NOT NULL,
    alt_kategori_id INT NOT NULL,
    marka_id INT NULL,

    baslik VARCHAR(100) NOT NULL,
    aciklama VARCHAR(1000) NOT NULL,

    cinsiyet ENUM(
        'KADIN',
        'ERKEK',
        'UNISEX'
    ) NOT NULL,

    beden VARCHAR(30) NOT NULL,

    urun_durumu ENUM(
        'ETIKETLI_YENI',
        'ETIKETSIZ_YENI',
        'COK_IYI',
        'IYI',
        'KULLANILMIS'
    ) NOT NULL,

    kusur_aciklamasi VARCHAR(1000) NULL,

    ilan_durumu ENUM(
        'TASLAK',
        'AKTIF',
        'REZERVE',
        'KIRALANDI',
        'SATILDI',
        'TAKAS_EDILDI',
        'PASIF',
        'ASKIDA',
        'ARSIVLENDI'
    ) NOT NULL DEFAULT 'TASLAK',

    goruntulenme_sayisi INT UNSIGNED
        NOT NULL DEFAULT 0,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (alt_kategori_id)
        REFERENCES alt_kategoriler(id),

    FOREIGN KEY (marka_id)
        REFERENCES markalar(id)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ilan_renkleri (
    ilan_id INT NOT NULL,
    renk_id INT NOT NULL,

    PRIMARY KEY (ilan_id, renk_id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    FOREIGN KEY (renk_id)
        REFERENCES renkler(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ilan_stilleri (
    ilan_id INT NOT NULL,
    stil_id INT NOT NULL,

    PRIMARY KEY (ilan_id, stil_id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    FOREIGN KEY (stil_id)
        REFERENCES stiller(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ilan_satis (
    ilan_id INT PRIMARY KEY,

    satis_fiyati DECIMAL(10,2) NOT NULL,
    teklif_acik BOOLEAN NOT NULL DEFAULT TRUE,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    CHECK (satis_fiyati > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ilan_takas (
    ilan_id INT PRIMARY KEY,

    tahmini_deger DECIMAL(10,2) NOT NULL,
    para_farki_acik BOOLEAN NOT NULL DEFAULT TRUE,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    CHECK (tahmini_deger > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ilan_kiralama (
    ilan_id INT PRIMARY KEY,

    gunluk_ucret DECIMAL(10,2) NOT NULL,
    tahmini_deger DECIMAL(10,2) NOT NULL,
    depozito DECIMAL(10,2) NOT NULL,

    minimum_gun INT NOT NULL DEFAULT 1,
    maksimum_gun INT NOT NULL DEFAULT 30,

    aktif BOOLEAN NOT NULL DEFAULT TRUE,

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    CHECK (gunluk_ucret > 0),
    CHECK (tahmini_deger > 0),
    CHECK (depozito > 0),
    CHECK (depozito <= tahmini_deger),
    CHECK (minimum_gun BETWEEN 1 AND 30),
    CHECK (maksimum_gun BETWEEN 1 AND 30),
    CHECK (maksimum_gun >= minimum_gun)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ilan_ek_bilgileri (
    ilan_id INT PRIMARY KEY,

    kumas VARCHAR(150) NULL,
    urun_uzunlugu_cm DECIMAL(6,2) NULL,
    gogus_olcusu_cm DECIMAL(6,2) NULL,
    bel_olcusu_cm DECIMAL(6,2) NULL,
    kalca_olcusu_cm DECIMAL(6,2) NULL,

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id),

    CHECK (urun_uzunlugu_cm > 0),
    CHECK (gogus_olcusu_cm > 0),
    CHECK (bel_olcusu_cm > 0),
    CHECK (kalca_olcusu_cm > 0)
) ENGINE=InnoDB;