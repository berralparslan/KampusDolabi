USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS kullanici_takipleri (
    takip_eden_id INT NOT NULL,
    takip_edilen_id INT NOT NULL,

    takip_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (takip_eden_id, takip_edilen_id),

    FOREIGN KEY (takip_eden_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (takip_edilen_id)
        REFERENCES kullanicilar(id),

    CHECK (takip_eden_id <> takip_edilen_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS kullanici_engelleri (
    engelleyen_id INT NOT NULL,
    engellenen_id INT NOT NULL,

    engelleme_tarihi DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (engelleyen_id, engellenen_id),

    FOREIGN KEY (engelleyen_id)
        REFERENCES kullanicilar(id),

    FOREIGN KEY (engellenen_id)
        REFERENCES kullanicilar(id),

    CHECK (engelleyen_id <> engellenen_id)
) ENGINE=InnoDB;