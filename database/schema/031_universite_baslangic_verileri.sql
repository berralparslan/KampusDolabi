USE kampus_dolabi;

SET NAMES utf8mb4;

-- Üniversite

INSERT INTO universiteler (ad)
VALUES ('Bolu Abant İzzet Baysal Üniversitesi')
ON DUPLICATE KEY UPDATE ad = universiteler.ad;

SET @universite_id = (
    SELECT id
    FROM universiteler
    WHERE ad = 'Bolu Abant İzzet Baysal Üniversitesi'
);

-- Kampüs

INSERT INTO kampusler (universite_id, ad)
VALUES (@universite_id, 'Gölköy Kampüsü')
ON DUPLICATE KEY UPDATE ad = kampusler.ad;

-- Fakülte

INSERT INTO fakulteler (universite_id, ad)
VALUES (@universite_id, 'Mühendislik Fakültesi')
ON DUPLICATE KEY UPDATE ad = fakulteler.ad;

SET @fakulte_id = (
    SELECT id
    FROM fakulteler
    WHERE universite_id = @universite_id
    AND ad = 'Mühendislik Fakültesi'
);

-- Bölüm

INSERT INTO bolumler (fakulte_id, ad)
VALUES (@fakulte_id, 'Bilgisayar Mühendisliği')
ON DUPLICATE KEY UPDATE ad = bolumler.ad;