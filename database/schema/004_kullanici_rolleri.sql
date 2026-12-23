USE kampus_dolabi;

CREATE TABLE IF NOT EXISTS roller (
    id INT AUTO_INCREMENT PRIMARY KEY,
    rol_adi VARCHAR(30) NOT NULL UNIQUE,
    aciklama VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

INSERT INTO roller (rol_adi, aciklama)
VALUES
    ('STUDENT', 'Ogrenci kullanicisi'),
    ('ADMIN', 'Sistem yoneticisi'),
    ('SUPER_ADMIN', 'Ust duzey yonetici')
ON DUPLICATE KEY UPDATE rol_adi = roller.rol_adi;