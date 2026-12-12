USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS kullanici_guven_puanlari (
    kullanici_id INT PRIMARY KEY,

    guven_puani INT NOT NULL DEFAULT 70,

    basarili_islem_sayisi INT UNSIGNED
        NOT NULL DEFAULT 0,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    CHECK (guven_puani BETWEEN 0 AND 100)

) ENGINE=InnoDB;


CREATE TABLE IF NOT EXISTS guven_puani_gecmisi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    islem_turu ENUM(
        'BASLANGIC_PUANI',
        'BASARILI_SATIS',
        'BASARILI_TAKAS',
        'BASARILI_KIRALAMA',
        'ZAMANINDA_HASARSIZ_IADE',
        'BULUSMAYA_GELMEME',
        'GEC_IADE',
        'URUN_HASARI',
        'YANILTICI_ILAN',
        'KOTUYE_KULLANIM',
        'IADE_ETMEME',
        'DOLANDIRICILIK',
        'ADMIN_DUZELTME'
    ) NOT NULL,

    onceki_puan INT NOT NULL,

    sonraki_puan INT NOT NULL,

    puan_degisimi INT NOT NULL,

    kaynak_turu ENUM(
        'SATIS',
        'TAKAS',
        'KIRALAMA',
        'SIKAYET',
        'SISTEM',
        'ADMIN'
    ) NOT NULL,

    kaynak_id BIGINT NULL,

    admin_id INT NULL,

    aciklama VARCHAR(500) NOT NULL,

    islem_anahtari VARCHAR(150) NOT NULL UNIQUE,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (admin_id)
        REFERENCES kullanicilar(id),

    CHECK (onceki_puan BETWEEN 0 AND 100),

    CHECK (sonraki_puan BETWEEN 0 AND 100),

    CHECK (
        sonraki_puan - onceki_puan =
        puan_degisimi
    ),

    INDEX idx_guven_gecmisi
        (kullanici_id, olusturma_tarihi)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kullanici_degerlendirmeleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    degerlendiren_id INT NOT NULL,

    degerlendirilen_id INT NOT NULL,

    satis_siparis_id BIGINT NULL,

    takas_islem_id BIGINT NULL,

    kiralama_islem_id BIGINT NULL,

    yildiz INT NOT NULL,

    yorum VARCHAR(500) NULL,

    durum ENUM(
        'BEKLIYOR',
        'YAYINLANDI',
        'GIZLENDI'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    duzenleme_tarihi DATETIME NULL,

    yayinlanma_tarihi DATETIME NULL,

    FOREIGN KEY (degerlendiren_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (degerlendirilen_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (satis_siparis_id)
        REFERENCES satis_siparisleri(id),

    FOREIGN KEY (takas_islem_id)
        REFERENCES takas_islemleri(id),

    FOREIGN KEY (kiralama_islem_id)
        REFERENCES kiralama_islemleri(id),

    UNIQUE (satis_siparis_id, degerlendiren_id),

    UNIQUE (takas_islem_id, degerlendiren_id),

    UNIQUE (kiralama_islem_id, degerlendiren_id),

    CHECK (degerlendiren_id <> degerlendirilen_id),

    CHECK (yildiz BETWEEN 1 AND 5),

    CHECK (
        (satis_siparis_id IS NOT NULL) +
        (takas_islem_id IS NOT NULL) +
        (kiralama_islem_id IS NOT NULL) = 1
    ),

    INDEX idx_degerlendirilen_kullanici
        (degerlendirilen_id, durum)

) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS rozetler (
    id INT AUTO_INCREMENT PRIMARY KEY,

    rozet_kodu VARCHAR(50) NOT NULL UNIQUE,

    ad VARCHAR(100) NOT NULL,

    aciklama VARCHAR(500) NOT NULL,

    ikon_yolu VARCHAR(500) NULL,

    hedef_sayi INT UNSIGNED NOT NULL DEFAULT 1,

    minimum_guven_puani INT NULL,

    aktif BOOLEAN NOT NULL DEFAULT TRUE,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CHECK (hedef_sayi > 0),

    CHECK (minimum_guven_puani BETWEEN 0 AND 100)

) ENGINE=InnoDB;


CREATE TABLE IF NOT EXISTS kullanici_rozetleri (
    kullanici_id INT NOT NULL,

    rozet_id INT NOT NULL,

    kazanma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    profilde_goster BOOLEAN NOT NULL DEFAULT TRUE,

    aktif BOOLEAN NOT NULL DEFAULT TRUE,

    geri_alinma_tarihi DATETIME NULL,

    PRIMARY KEY (kullanici_id, rozet_id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (rozet_id)
        REFERENCES rozetler(id)

) ENGINE=InnoDB;


CREATE TABLE IF NOT EXISTS rozet_gecmisi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    rozet_id INT NOT NULL,

    islem_turu ENUM(
        'KAZANILDI',
        'GERI_ALINDI',
        'TEKRAR_VERILDI'
    ) NOT NULL,

    admin_id INT NULL,

    aciklama VARCHAR(500) NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (rozet_id)
        REFERENCES rozetler(id),

    FOREIGN KEY (admin_id)
        REFERENCES kullanicilar(id),

    INDEX idx_rozet_gecmisi
        (kullanici_id, olusturma_tarihi)

) ENGINE=InnoDB;

INSERT INTO rozetler (
    rozet_kodu,
    ad,
    aciklama,
    hedef_sayi,
    minimum_guven_puani
)
VALUES
    (
        'DOGRULANMIS_OGRENCI',
        'Doğrulanmış Öğrenci',
        'Öğrenci e-postasını doğruladı.',
        1, NULL
    ),
    (
        'ILK_ALISVERIS',
        'İlk Alışveriş',
        'İlk başarılı alışverişini tamamladı.',
        1, NULL
    ),
    (
        'TAKAS_USTASI',
        'Takas Ustası',
        '10 başarılı takas tamamladı.',
        10, NULL
    ),
    (
        'GUVENILIR_KIRACI',
        'Güvenilir Kiracı',
        '10 zamanında ve hasarsız iade yaptı.',
        10, NULL
    ),
    (
        'GUVENILIR_UYE',
        'Güvenilir Üye',
        '90 güven puanına ve 10 başarılı işleme ulaştı.',
        10, 90
    ),
    (
        'SURDURULEBILIR_MODA',
        'Sürdürülebilir Moda',
        '25 ikinci el ürün işlemi tamamladı.',
        25, NULL
    ),
    (
        'POPULER_DOLAP',
        'Popüler Dolap',
        '50 farklı kullanıcının favorisine girdi.',
        50, NULL
    ),
    (
        'AKTIF_DOLAP',
        'Aktif Dolap',
        '10 aktif ilana ulaştı.',
        10, NULL
    ),
    (
        'ICERIK_URETICISI',
        'İçerik Üreticisi',
        '10 Reels paylaştı.',
        10, NULL
    )
ON DUPLICATE KEY UPDATE
    rozet_kodu = rozetler.rozet_kodu;