USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS sohbetler (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici1_id INT NOT NULL,

    kullanici2_id INT NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    son_mesaj_tarihi DATETIME NULL,

    UNIQUE (kullanici1_id, kullanici2_id),

    FOREIGN KEY (kullanici1_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (kullanici2_id)
        REFERENCES kullanicilar(id),

    CHECK (kullanici1_id < kullanici2_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sohbet_katilimcilari (
    sohbet_id BIGINT NOT NULL,

    kullanici_id INT NOT NULL,

    sabitlendi BOOLEAN NOT NULL DEFAULT FALSE,

    sabitleme_tarihi DATETIME NULL,

    arsivlendi BOOLEAN NOT NULL DEFAULT FALSE,

    sessize_alindi BOOLEAN NOT NULL DEFAULT FALSE,

    son_okuma_tarihi DATETIME NULL,

    PRIMARY KEY (sohbet_id, kullanici_id),

    FOREIGN KEY (sohbet_id)
        REFERENCES sohbetler(id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    INDEX idx_sohbet_katilimci
        (kullanici_id, arsivlendi, sabitlendi)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS mesajlar (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    sohbet_id BIGINT NOT NULL,

    gonderen_id INT NOT NULL,

    mesaj_turu ENUM(
        'METIN',
        'FOTOGRAF',
        'ILAN',
        'REELS'
    ) NOT NULL DEFAULT 'METIN',

    icerik VARCHAR(2000) NULL,

    yanitlanan_mesaj_id BIGINT NULL,

    gonderilme_tarihi DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    duzenleme_tarihi DATETIME(6) NULL,

    geri_alindi BOOLEAN NOT NULL DEFAULT FALSE,

    geri_alinma_tarihi DATETIME(6) NULL,

    UNIQUE (id, sohbet_id),

    FOREIGN KEY (sohbet_id, gonderen_id)
        REFERENCES sohbet_katilimcilari(
            sohbet_id, kullanici_id
        ),

    FOREIGN KEY (yanitlanan_mesaj_id, sohbet_id)
        REFERENCES mesajlar(id, sohbet_id),

    CHECK (
        mesaj_turu <> 'METIN'
        OR geri_alindi = TRUE
        OR (
            icerik IS NOT NULL
            AND CHAR_LENGTH(TRIM(icerik)) > 0
        )
    ),

    INDEX idx_mesaj_sohbet_tarih
        (sohbet_id, gonderilme_tarihi)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS mesaj_fotograflari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    mesaj_id BIGINT NOT NULL,

    dosya_yolu VARCHAR(500) NOT NULL,

    dosya_formati ENUM(
        'JPG',
        'PNG',
        'WEBP'
    ) NOT NULL,

    dosya_boyutu BIGINT UNSIGNED NOT NULL,

    sira INT NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    UNIQUE (mesaj_id, sira),

    FOREIGN KEY (mesaj_id)
        REFERENCES mesajlar(id),

    CHECK (sira BETWEEN 1 AND 5),

    CHECK (dosya_boyutu BETWEEN 1 AND 5000000)
) ENGINE=InnoDB;


CREATE TABLE IF NOT EXISTS mesaj_ilanlari (
    mesaj_id BIGINT PRIMARY KEY,

    ilan_id INT NOT NULL,

    FOREIGN KEY (mesaj_id)
        REFERENCES mesajlar(id),

    FOREIGN KEY (ilan_id)
        REFERENCES ilanlar(id)
) ENGINE=InnoDB;


CREATE TABLE IF NOT EXISTS mesaj_reelsleri (
    mesaj_id BIGINT PRIMARY KEY,

    reels_id INT NOT NULL,

    FOREIGN KEY (mesaj_id)
        REFERENCES mesajlar(id),

    FOREIGN KEY (reels_id)
        REFERENCES reels(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS mesaj_tepkileri (
    mesaj_id BIGINT NOT NULL,

    kullanici_id INT NOT NULL,

    sohbet_id BIGINT NOT NULL,

    emoji VARCHAR(32) NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (mesaj_id, kullanici_id),

    FOREIGN KEY (mesaj_id, sohbet_id)
        REFERENCES mesajlar(id, sohbet_id),

    FOREIGN KEY (sohbet_id, kullanici_id)
        REFERENCES sohbet_katilimcilari(
            sohbet_id, kullanici_id
        ),

    CHECK (CHAR_LENGTH(TRIM(emoji)) > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS mesaj_duzenleme_gecmisi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    mesaj_id BIGINT NOT NULL,

    onceki_icerik VARCHAR(2000) NULL,

    yeni_icerik VARCHAR(2000) NULL,

    islem_turu ENUM(
        'DUZENLEME',
        'GERI_ALMA'
    ) NOT NULL,

    islem_tarihi DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    FOREIGN KEY (mesaj_id)
        REFERENCES mesajlar(id),

    INDEX idx_mesaj_gecmis
        (mesaj_id, islem_tarihi)
) ENGINE=InnoDB;