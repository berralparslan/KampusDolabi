USE kampus_dolabi;

-- 1. Yönetici yetkileri

CREATE TABLE IF NOT EXISTS admin_yetkileri (
    id INT AUTO_INCREMENT PRIMARY KEY,
    yetki_kodu VARCHAR(80) NOT NULL UNIQUE,
    ad VARCHAR(100) NOT NULL,
    aciklama VARCHAR(500) NOT NULL,
    aktif BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;


-- 2. Rollere verilen yönetici yetkileri

CREATE TABLE IF NOT EXISTS rol_admin_yetkileri (
    rol_id INT NOT NULL,
    yetki_id INT NOT NULL,

    PRIMARY KEY (rol_id, yetki_id),

    FOREIGN KEY (rol_id)
        REFERENCES roller(id),

    FOREIGN KEY (yetki_id)
        REFERENCES admin_yetkileri(id)

) ENGINE=InnoDB;


-- 3. Yönetici işlem kayıtları

CREATE TABLE IF NOT EXISTS admin_islem_kayitlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    admin_id INT NOT NULL,
    islem_turu VARCHAR(80) NOT NULL,
    hedef_turu VARCHAR(80) NOT NULL,
    hedef_id BIGINT NULL,
    onceki_deger JSON NULL,
    sonraki_deger JSON NULL,
    aciklama VARCHAR(2000) NOT NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (admin_id)
        REFERENCES kullanicilar(id),

    INDEX idx_admin_islem_tarihi
        (admin_id, olusturma_tarihi),

    INDEX idx_admin_islem_hedefi
        (hedef_turu, hedef_id)

) ENGINE=InnoDB;


-- 4. Yönetici onay talepleri

CREATE TABLE IF NOT EXISTS admin_onay_talepleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    talep_eden_admin_id INT NOT NULL,
    hedef_kullanici_id INT NOT NULL,

    talep_turu ENUM(
        'KALICI_HESAP_KAPATMA',
        'ROL_DEGISIKLIGI'
    ) NOT NULL,

    talep_detaylari JSON NULL,

    gerekce VARCHAR(2000) NOT NULL,

    durum ENUM(
        'BEKLIYOR',
        'ONAYLANDI',
        'REDDEDILDI',
        'IPTAL_EDILDI'
    ) NOT NULL DEFAULT 'BEKLIYOR',

    karar_veren_admin_id INT NULL,

    karar_aciklamasi VARCHAR(1000) NULL,

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    karar_tarihi DATETIME NULL,

    FOREIGN KEY (talep_eden_admin_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (hedef_kullanici_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (karar_veren_admin_id)
        REFERENCES kullanicilar(id),

    CHECK (
        talep_eden_admin_id <> hedef_kullanici_id
    ),

    CHECK (
        karar_veren_admin_id IS NULL
        OR karar_veren_admin_id <> talep_eden_admin_id
    ),

    CHECK (
        karar_veren_admin_id IS NULL
        OR karar_veren_admin_id <> hedef_kullanici_id
    ),

    CHECK (
        CHAR_LENGTH(TRIM(gerekce)) > 0
    ),

    CHECK (
        (
            durum IN ('ONAYLANDI', 'REDDEDILDI')
            AND karar_veren_admin_id IS NOT NULL
            AND karar_tarihi IS NOT NULL
            AND karar_aciklamasi IS NOT NULL
        )
        OR
        (
            durum IN ('BEKLIYOR', 'IPTAL_EDILDI')
            AND karar_veren_admin_id IS NULL
        )
    )

) ENGINE=InnoDB;


-- 5. Sistem duyuruları

CREATE TABLE IF NOT EXISTS sistem_duyurulari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    admin_id INT NOT NULL,

    baslik VARCHAR(200) NOT NULL,
    icerik VARCHAR(4000) NOT NULL,

    duyuru_turu ENUM(
        'GENEL',
        'BAKIM',
        'GUVENLIK',
        'GUNCELLEME',
        'ETKINLIK'
    ) NOT NULL DEFAULT 'GENEL',

    hedef_turu ENUM(
        'TUM_KULLANICILAR',
        'KAMPUS',
        'ROL'
    ) NOT NULL DEFAULT 'TUM_KULLANICILAR',

    kampus_id INT NULL,
    rol_id INT NULL,

    yayin_baslangic DATETIME NOT NULL,
    yayin_bitis DATETIME NULL,

    durum ENUM(
        'TASLAK',
        'PLANLANDI',
        'YAYINLANDI',
        'PASIF'
    ) NOT NULL DEFAULT 'TASLAK',

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (admin_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (kampus_id)
        REFERENCES kampusler(id),

    FOREIGN KEY (rol_id)
        REFERENCES roller(id),

    CHECK (
        yayin_bitis IS NULL
        OR yayin_bitis > yayin_baslangic
    ),

    CHECK (
        (hedef_turu = 'TUM_KULLANICILAR'
            AND kampus_id IS NULL
            AND rol_id IS NULL)
        OR
        (hedef_turu = 'KAMPUS'
            AND kampus_id IS NOT NULL
            AND rol_id IS NULL)
        OR
        (hedef_turu = 'ROL'
            AND rol_id IS NOT NULL
            AND kampus_id IS NULL)
    )

) ENGINE=InnoDB;


-- 6. Duyuru okunma kayıtları

CREATE TABLE IF NOT EXISTS duyuru_okunma_kayitlari (
    duyuru_id BIGINT NOT NULL,
    kullanici_id INT NOT NULL,

    okunma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (duyuru_id, kullanici_id),

    FOREIGN KEY (duyuru_id)
        REFERENCES sistem_duyurulari(id),

    FOREIGN KEY (kullanici_id)
        REFERENCES kullanicilar(id)

) ENGINE=InnoDB;


-- 7. Sistem ayarları

CREATE TABLE IF NOT EXISTS sistem_ayarlari (
    ayar_kodu VARCHAR(100) PRIMARY KEY,
    ayar_degeri VARCHAR(1000) NOT NULL,
    aciklama VARCHAR(500) NOT NULL,
    guncelleyen_admin_id INT NULL,

    guncelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (guncelleyen_admin_id)
        REFERENCES kullanicilar(id)

) ENGINE=InnoDB;


-- 8. Yedekleme geçmişi

CREATE TABLE IF NOT EXISTS sistem_yedekleme_kayitlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    admin_id INT NULL,

    yedek_turu ENUM(
        'OTOMATIK',
        'MANUEL'
    ) NOT NULL,

    kapsam ENUM(
        'VERITABANI',
        'MEDYA',
        'TAM_YEDEK'
    ) NOT NULL,

    dosya_yolu VARCHAR(1000) NULL,
    dosya_boyutu BIGINT UNSIGNED NULL,

    durum ENUM(
        'BASLADI',
        'BASARILI',
        'BASARISIZ'
    ) NOT NULL DEFAULT 'BASLADI',

    hata_aciklamasi VARCHAR(2000) NULL,

    baslangic_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    bitis_tarihi DATETIME NULL,
    saklama_son_tarihi DATETIME NULL,

    FOREIGN KEY (admin_id)
        REFERENCES kullanicilar(id),

    CHECK (
        bitis_tarihi IS NULL
        OR bitis_tarihi >= baslangic_tarihi
    )

) ENGINE=InnoDB;


-- 9. Yönetici rapor kayıtları

CREATE TABLE IF NOT EXISTS admin_raporlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    admin_id INT NOT NULL,

    rapor_turu ENUM(
        'KULLANICI',
        'SATIS',
        'TAKAS',
        'KIRALAMA',
        'SIKAYET',
        'FINANS',
        'GENEL'
    ) NOT NULL,

    kampus_id INT NULL,

    baslangic_tarihi DATE NOT NULL,
    bitis_tarihi DATE NOT NULL,

    dosya_yolu VARCHAR(1000) NULL,

    durum ENUM(
        'HAZIRLANIYOR',
        'TAMAMLANDI',
        'BASARISIZ'
    ) NOT NULL DEFAULT 'HAZIRLANIYOR',

    olusturma_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (admin_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (kampus_id)
        REFERENCES kampusler(id),

    CHECK (
        bitis_tarihi >= baslangic_tarihi
    )

) ENGINE=InnoDB;


-- Varsayılan sistem ayarları

INSERT INTO sistem_ayarlari
    (ayar_kodu, ayar_degeri, aciklama)
VALUES
    ('BAKIM_MODU', 'false',
     'Bakım modu etkinlik durumu'),

    ('YEDEKLEME_AKTIF', 'true',
     'Otomatik yedekleme durumu'),

    ('YEDEK_SAKLAMA_GUN', '30',
     'Yedeklerin saklanma süresi'),

    ('ADMIN_LOG_SAKLAMA_GUN', '365',
     'Yönetici işlem kayıtlarının saklanma süresi'),

    ('YENI_ISLEMLER_AKTIF', 'true',
     'Yeni alışveriş işlemlerinin durumu')

ON DUPLICATE KEY UPDATE
    ayar_kodu = sistem_ayarlari.ayar_kodu;


-- Varsayılan yönetici yetkileri

INSERT INTO admin_yetkileri
    (yetki_kodu, ad, aciklama)
VALUES
    ('KULLANICI_GORUNTULE', 'Kullanıcı görüntüleme',
     'Kullanıcı bilgilerini inceleme'),

    ('KULLANICI_KISITLA', 'Kullanıcı kısıtlama',
     'Geçici kullanıcı yaptırımları'),

    ('ICERIK_YONET', 'İçerik yönetimi',
     'İlan ve Reels moderasyonu'),

    ('SIKAYET_YONET', 'Şikâyet yönetimi',
     'Şikâyetleri inceleme'),

    ('ITIRAZ_YONET', 'İtiraz yönetimi',
     'İtirazları inceleme'),

    ('ODEME_YONET', 'Ödeme yönetimi',
     'Güvenli ödeme uyuşmazlıklarını çözme'),

    ('BAKIYE_DUZELT', 'Bakiye düzeltme',
     'Kayıtlı bakiye düzeltmesi yapma'),

    ('GUVEN_PUANI_YONET', 'Güven puanı yönetimi',
     'Güven puanını gerekçeli düzenleme'),

    ('ROZET_YONET', 'Rozet yönetimi',
     'Kullanıcı rozetlerini yönetme'),

    ('ALGORITMA_YONET', 'Algoritma yönetimi',
     'Öneri algoritması ayarlarını yönetme'),

    ('DUYURU_YONET', 'Duyuru yönetimi',
     'Sistem duyurularını yönetme'),

    ('RAPOR_OLUSTUR', 'Rapor oluşturma',
     'Yönetim raporları oluşturma'),

    ('SISTEM_AYARLARI_YONET', 'Sistem ayarları',
     'Sistem ayarlarını değiştirme'),

    ('YEDEKLEME_YONET', 'Yedekleme yönetimi',
     'Sistem yedeklerini yönetme'),

    ('ADMIN_ROL_YONET', 'Yönetici rolü yönetimi',
     'Yönetici rollerini değiştirme'),

    ('KALICI_KAPATMA_ONAYLA', 'Hesap kapatma onayı',
     'Kalıcı hesap kapatma taleplerini onaylama')

ON DUPLICATE KEY UPDATE
    yetki_kodu = admin_yetkileri.yetki_kodu;

    -- ADMIN yetkileri

INSERT INTO rol_admin_yetkileri
    (rol_id, yetki_id)
SELECT
    2, id
FROM admin_yetkileri
WHERE yetki_kodu NOT IN (
    'SISTEM_AYARLARI_YONET',
    'YEDEKLEME_YONET',
    'ADMIN_ROL_YONET',
    'KALICI_KAPATMA_ONAYLA'
)
ON DUPLICATE KEY UPDATE
    rol_id = rol_admin_yetkileri.rol_id;


-- SUPER_ADMIN yetkileri

INSERT INTO rol_admin_yetkileri
    (rol_id, yetki_id)
SELECT
    3, id
FROM admin_yetkileri
WHERE yetki_kodu IN (
    'KULLANICI_GORUNTULE',
    'KULLANICI_KISITLA',
    'ICERIK_YONET',
    'SIKAYET_YONET',
    'ITIRAZ_YONET',
    'ODEME_YONET',
    'BAKIYE_DUZELT',
    'GUVEN_PUANI_YONET',
    'ROZET_YONET',
    'ALGORITMA_YONET',
    'DUYURU_YONET',
    'RAPOR_OLUSTUR',
    'SISTEM_AYARLARI_YONET',
    'YEDEKLEME_YONET',
    'ADMIN_ROL_YONET',
    'KALICI_KAPATMA_ONAYLA'
)
ON DUPLICATE KEY UPDATE
    rol_id = rol_admin_yetkileri.rol_id;