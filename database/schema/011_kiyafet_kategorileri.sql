USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS kategoriler (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ad VARCHAR(100) NOT NULL UNIQUE,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    sira INT NOT NULL DEFAULT 0
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS alt_kategoriler (
    id INT AUTO_INCREMENT PRIMARY KEY,
    kategori_id INT NOT NULL,
    ad VARCHAR(100) NOT NULL,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    sira INT NOT NULL DEFAULT 0,

    UNIQUE (kategori_id, ad),

    FOREIGN KEY (kategori_id)
        REFERENCES kategoriler(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS markalar (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ad VARCHAR(100) NOT NULL UNIQUE,
    aktif BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

INSERT INTO kategoriler (ad, sira)
VALUES
    ('Üst Giyim', 1),
    ('Alt Giyim', 2),
    ('Dış Giyim', 3),
    ('Elbise ve Tulum', 4),
    ('Takımlar', 5),
    ('Ayakkabı', 6),
    ('Çanta', 7),
    ('Aksesuar', 8)
ON DUPLICATE KEY UPDATE ad = kategoriler.ad;

INSERT INTO alt_kategoriler (kategori_id, ad, sira)
SELECT k.id, a.ad, a.sira
FROM kategoriler k
JOIN (
    SELECT 'Üst Giyim' AS kategori, 'Tişört' AS ad, 1 AS sira
    UNION ALL SELECT 'Üst Giyim', 'Gömlek', 2
    UNION ALL SELECT 'Üst Giyim', 'Bluz', 3
    UNION ALL SELECT 'Üst Giyim', 'Kazak', 4
    UNION ALL SELECT 'Üst Giyim', 'Sweatshirt', 5
    UNION ALL SELECT 'Üst Giyim', 'Hırka', 6
    UNION ALL SELECT 'Üst Giyim', 'Crop Top', 7
    UNION ALL SELECT 'Üst Giyim', 'Atlet', 8

    UNION ALL SELECT 'Alt Giyim', 'Pantolon', 1
    UNION ALL SELECT 'Alt Giyim', 'Jean', 2
    UNION ALL SELECT 'Alt Giyim', 'Şort', 3
    UNION ALL SELECT 'Alt Giyim', 'Etek', 4
    UNION ALL SELECT 'Alt Giyim', 'Tayt', 5
    UNION ALL SELECT 'Alt Giyim', 'Eşofman Altı', 6

    UNION ALL SELECT 'Dış Giyim', 'Mont', 1
    UNION ALL SELECT 'Dış Giyim', 'Kaban', 2
    UNION ALL SELECT 'Dış Giyim', 'Ceket', 3
    UNION ALL SELECT 'Dış Giyim', 'Blazer', 4
    UNION ALL SELECT 'Dış Giyim', 'Trençkot', 5
    UNION ALL SELECT 'Dış Giyim', 'Yelek', 6

    UNION ALL SELECT 'Elbise ve Tulum', 'Günlük Elbise', 1
    UNION ALL SELECT 'Elbise ve Tulum', 'Abiye', 2
    UNION ALL SELECT 'Elbise ve Tulum', 'Mezuniyet Elbisesi', 3
    UNION ALL SELECT 'Elbise ve Tulum', 'Tulum', 4

    UNION ALL SELECT 'Takımlar', 'Takım Elbise', 1
    UNION ALL SELECT 'Takımlar', 'İkili Takım', 2
    UNION ALL SELECT 'Takımlar', 'Spor Takım', 3
    UNION ALL SELECT 'Takımlar', 'Kombin Seti', 4

    UNION ALL SELECT 'Ayakkabı', 'Sneaker', 1
    UNION ALL SELECT 'Ayakkabı', 'Bot', 2
    UNION ALL SELECT 'Ayakkabı', 'Çizme', 3
    UNION ALL SELECT 'Ayakkabı', 'Topuklu Ayakkabı', 4
    UNION ALL SELECT 'Ayakkabı', 'Klasik Ayakkabı', 5
    UNION ALL SELECT 'Ayakkabı', 'Sandalet', 6

    UNION ALL SELECT 'Çanta', 'Omuz Çantası', 1
    UNION ALL SELECT 'Çanta', 'Sırt Çantası', 2
    UNION ALL SELECT 'Çanta', 'El Çantası', 3
    UNION ALL SELECT 'Çanta', 'Çapraz Çanta', 4

    UNION ALL SELECT 'Aksesuar', 'Takı', 1
    UNION ALL SELECT 'Aksesuar', 'Kemer', 2
    UNION ALL SELECT 'Aksesuar', 'Gözlük', 3
    UNION ALL SELECT 'Aksesuar', 'Şapka', 4
    UNION ALL SELECT 'Aksesuar', 'Bere', 5
    UNION ALL SELECT 'Aksesuar', 'Şal', 6
    UNION ALL SELECT 'Aksesuar', 'Atkı', 7
    UNION ALL SELECT 'Aksesuar', 'Saat', 8
) a ON k.ad = a.kategori
ON DUPLICATE KEY UPDATE
    ad = alt_kategoriler.ad;