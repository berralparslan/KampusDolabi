USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS teslimat_dogrulamalari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    teslim_eden_id INT NOT NULL,

    teslim_alan_id INT NOT NULL,
    teslim_eden_geldi BOOLEAN NOT NULL DEFAULT FALSE,

    teslim_alan_geldi BOOLEAN NOT NULL DEFAULT FALSE,

    teslim_eden_gelis_tarihi DATETIME NULL,

    teslim_alan_gelis_tarihi DATETIME NULL,

    islem_turu ENUM(
        'SATIS',
        'TAKAS',
        'KIRALAMA_TESLIM',
        'KIRALAMA_IADE'
    ) NOT NULL,

    durum ENUM(
        'BEKLIYOR',
        'DOGRULAMA_BEKLIYOR',
        'ONAY_BEKLIYOR',
        'TAMAMLANDI',
        'IPTAL_EDILDI',
        'INCELEMEDE'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    tamamlanma_tarihi DATETIME NULL,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (teslim_eden_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (teslim_alan_id)
        REFERENCES kullanicilar(id),

    CHECK (teslim_eden_id <> teslim_alan_id),

    INDEX idx_teslimat_durum (durum)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS teslimat_kodlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    dogrulama_id BIGINT NOT NULL,

    kod_sahibi_id INT NOT NULL,

    kod_hash VARCHAR(255) NOT NULL,

    hatali_deneme_sayisi INT NOT NULL DEFAULT 0,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    son_gecerlilik_tarihi DATETIME NOT NULL,

    kullanildi BOOLEAN NOT NULL DEFAULT FALSE,

    iptal_edildi BOOLEAN NOT NULL DEFAULT FALSE,

    dogrulama_tarihi DATETIME NULL,

    FOREIGN KEY (dogrulama_id)
        REFERENCES teslimat_dogrulamalari(id),

    FOREIGN KEY (kod_sahibi_id)
        REFERENCES kullanicilar(id),

    CHECK (hatali_deneme_sayisi BETWEEN 0 AND 5),

    CHECK (
        son_gecerlilik_tarihi > olusturma_tarihi
    ),

    CHECK (
        kullanildi = FALSE
        OR dogrulama_tarihi IS NOT NULL
    ),

    INDEX idx_teslimat_kod
        (dogrulama_id, kullanildi, iptal_edildi)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS teslimat_onaylari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    dogrulama_id BIGINT NOT NULL,

    kullanici_id INT NOT NULL,

    onay_durumu ENUM(
        'BEKLIYOR',
        'ONAYLANDI',
        'REDDEDILDI'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    aciklama VARCHAR(500) NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    onay_tarihi DATETIME NULL,

    FOREIGN KEY (dogrulama_id)
        REFERENCES teslimat_dogrulamalari(id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    UNIQUE (dogrulama_id, kullanici_id),

    CHECK (
        onay_durumu = 'BEKLIYOR'
        OR onay_tarihi IS NOT NULL
    )

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS satis_teslimatlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    siparis_id BIGINT NOT NULL,

    dogrulama_id BIGINT NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (siparis_id)
        REFERENCES satis_siparisleri(id),

    FOREIGN KEY (dogrulama_id)
        REFERENCES teslimat_dogrulamalari(id),

    UNIQUE (siparis_id),

    UNIQUE (dogrulama_id)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS takas_teslimatlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    takas_islem_id BIGINT NOT NULL,

    dogrulama_id BIGINT NOT NULL,

    teslimat_yonu ENUM(
        'TEKLIF_EDENDEN_ALANA',
        'TEKLIF_ALANDAN_EDENE'
    ) NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (takas_islem_id)
        REFERENCES takas_islemleri(id),

    FOREIGN KEY (dogrulama_id)
        REFERENCES teslimat_dogrulamalari(id),

    UNIQUE (takas_islem_id, teslimat_yonu),

    UNIQUE (dogrulama_id)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kiralama_dogrulama_baglantilari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kiralama_teslimat_id BIGINT NOT NULL,

    dogrulama_id BIGINT NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (kiralama_teslimat_id)
        REFERENCES kiralama_teslimatlari(id),

    FOREIGN KEY (dogrulama_id)
        REFERENCES teslimat_dogrulamalari(id),

    UNIQUE (kiralama_teslimat_id),

    UNIQUE (dogrulama_id)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS teslimat_guvenlik_gecmisi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    dogrulama_id BIGINT NOT NULL,

    kullanici_id INT NULL,

    islem_turu ENUM(
        'BULUSMAYA_GELDI',
        'KOD_OLUSTURULDU',
        'KOD_YENILENDI',
        'HATALI_KOD',
        'KOD_DOGRULANDI',
        'KOD_IPTAL_EDILDI',
        'KOD_SURESI_DOLDU',
        'TESLIMAT_ONAYLANDI',
        'TESLIMAT_REDDEDILDI',
        'TESLIMAT_TAMAMLANDI',
        'INCELEME_BASLATILDI',
        'TESLIMAT_IPTAL_EDILDI'
    ) NOT NULL,

    aciklama VARCHAR(500) NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (dogrulama_id)
        REFERENCES teslimat_dogrulamalari(id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    INDEX idx_teslimat_guvenlik_gecmisi
        (dogrulama_id, olusturma_tarihi)

) ENGINE=InnoDB;