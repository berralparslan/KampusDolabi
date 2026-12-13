-- LOCAL DEVELOPMENT AND TEST ONLY.
-- Never execute on a production database.

USE kampus_dolabi;

INSERT INTO kullanicilar
(
    ad, soyad, kullanici_adi, email,
    sifre_hash, rol_id,
    email_dogrulandi, hesap_durumu
)
SELECT
    'Melike', 'Test', 'melike_test01',
    'melike.test01@ogrenci.ibu.edu.tr',
    '!TEST_ONLY_NO_LOGIN!',
    id, TRUE, 'AKTIF'
FROM roller
WHERE rol_adi = 'STUDENT'
AND NOT EXISTS (
    SELECT 1 FROM kullanicilar
    WHERE kullanici_adi = 'melike_test01'
       OR email = 'melike.test01@ogrenci.ibu.edu.tr'
);

INSERT INTO kullanicilar
(
    ad, soyad, kullanici_adi, email,
    sifre_hash, rol_id,
    email_dogrulandi, hesap_durumu
)
SELECT
    'Test', 'Kullanici', 'melike_test02',
    'melike.test02@ogrenci.ibu.edu.tr',
    '!TEST_ONLY_NO_LOGIN!',
    id, TRUE, 'AKTIF'
FROM roller
WHERE rol_adi = 'STUDENT'
AND NOT EXISTS (
    SELECT 1 FROM kullanicilar
    WHERE kullanici_adi = 'melike_test02'
       OR email = 'melike.test02@ogrenci.ibu.edu.tr'
);

INSERT INTO profiller
    (kullanici_id, favoriler_gizli)
SELECT k.id, TRUE
FROM kullanicilar k
WHERE (
    (k.kullanici_adi = 'melike_test01'
     AND k.email = 'melike.test01@ogrenci.ibu.edu.tr')
    OR
    (k.kullanici_adi = 'melike_test02'
     AND k.email = 'melike.test02@ogrenci.ibu.edu.tr')
)
AND NOT EXISTS (
    SELECT 1 FROM profiller p
    WHERE p.kullanici_id = k.id
);

INSERT INTO kullanici_guven_puanlari
    (kullanici_id, guven_puani, basarili_islem_sayisi)
SELECT k.id, 70, 0
FROM kullanicilar k
WHERE (
    (k.kullanici_adi = 'melike_test01'
     AND k.email = 'melike.test01@ogrenci.ibu.edu.tr')
    OR
    (k.kullanici_adi = 'melike_test02'
     AND k.email = 'melike.test02@ogrenci.ibu.edu.tr')
)
AND NOT EXISTS (
    SELECT 1 FROM kullanici_guven_puanlari g
    WHERE g.kullanici_id = k.id
);
