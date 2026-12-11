USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS bildirimler (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    gonderen_id INT NULL,

    bildirim_turu ENUM(
        'MESAJ',
        'TAKIP',
        'YORUM',
        'YORUM_BEGENISI',
        'ETIKETLEME',
        'FAVORI',
        'FIYAT_DUSUSU',
        'KIRALAMA_MUSAIT',
        'SATIS',
        'TAKAS',
        'KIRALAMA',
        'ODEME',
        'BULUSMA',
        'HATIRLATMA',
        'SIKAYET',
        'ROZET',
        'DUYURU',
        'SISTEM'
    ) NOT NULL,

    baslik VARCHAR(150) NOT NULL,

    icerik VARCHAR(500) NOT NULL,

    hedef_turu VARCHAR(50) NULL,

    hedef_id BIGINT NULL,

    grup_anahtari VARCHAR(150) NULL,

    okundu BOOLEAN NOT NULL DEFAULT FALSE,

    okunma_tarihi DATETIME NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (gonderen_id)
        REFERENCES kullanicilar(id),

    INDEX idx_bildirim_kullanici
        (kullanici_id, okundu, olusturma_tarihi),

    INDEX idx_bildirim_grup
        (kullanici_id, grup_anahtari)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bildirim_tercihleri (
    kullanici_id INT PRIMARY KEY,

    mesaj_bildirimleri BOOLEAN NOT NULL DEFAULT TRUE,

    sosyal_bildirimler BOOLEAN NOT NULL DEFAULT TRUE,

    fiyat_bildirimleri BOOLEAN NOT NULL DEFAULT TRUE,

    eslesme_bildirimleri BOOLEAN NOT NULL DEFAULT TRUE,

    masaustu_bildirimleri BOOLEAN NOT NULL DEFAULT TRUE,

    sesli_bildirimler BOOLEAN NOT NULL DEFAULT TRUE,

    rahatsiz_etmeyin BOOLEAN NOT NULL DEFAULT FALSE,

    rahatsiz_etmeyin_baslangic TIME NULL,

    rahatsiz_etmeyin_bitis TIME NULL,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    CHECK (
        (rahatsiz_etmeyin_baslangic IS NULL
            AND rahatsiz_etmeyin_bitis IS NULL)
        OR
        (rahatsiz_etmeyin_baslangic IS NOT NULL
            AND rahatsiz_etmeyin_bitis IS NOT NULL
            AND rahatsiz_etmeyin_baslangic
                <> rahatsiz_etmeyin_bitis)
    )
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS zamanlanmis_bildirimler (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    kullanici_id INT NOT NULL,

    bildirim_turu ENUM(
        'ODEME_HATIRLATMA',
        'BULUSMA_HATIRLATMA',
        'KIRALAMA_IADE',
        'TEKLIF_SURESI',
        'DUYURU'
    ) NOT NULL,

    baslik VARCHAR(150) NOT NULL,

    icerik VARCHAR(500) NOT NULL,

    hedef_turu VARCHAR(50) NULL,

    hedef_id BIGINT NULL,

    gonderim_zamani DATETIME NOT NULL,

    durum ENUM(
        'BEKLIYOR',
        'GONDERILDI',
        'IPTAL_EDILDI'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    islem_anahtari VARCHAR(150) NOT NULL UNIQUE,

    gonderilme_tarihi DATETIME NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id),

    INDEX idx_zamanlanmis_bildirim
        (durum, gonderim_zamani)
) ENGINE=InnoDB;