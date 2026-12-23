USE kampus_dolabi;

DELIMITER $$

CREATE PROCEDURE demo_hesap_olustur()
BEGIN
    DECLARE v_id INT;
    DECLARE v_rol INT;
    DECLARE v_bolum INT;
    DECLARE i INT DEFAULT 1;

    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    START TRANSACTION;

    SELECT id INTO v_rol
    FROM roller
    WHERE rol_adi = 'STUDENT';

    SELECT id INTO v_bolum
    FROM bolumler
    WHERE ad = 'Bilgisayar Mühendisliği'
    LIMIT 1;

    IF v_rol IS NULL OR v_bolum IS NULL THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Rol veya bölüm bulunamadı.';
    END IF;

    WHILE i <= 2 DO

        INSERT INTO kullanicilar
        (ad, soyad, kullanici_adi, email,
         sifre_hash, rol_id, bolum_id,
         email_dogrulandi, hesap_durumu)
        VALUES (
            'Demo',
            IF(i=1,'Alıcı','Satıcı'),
            IF(i=1,'demo_alici','demo_satici'),
            IF(i=1,'demo_alici@example.invalid',
                   'demo_satici@example.invalid'),
            IF(i=1,
            '$2a$12$KvcObiFusSav1DTSR4Ao7.Wh7JtxzTvZsinQn0b1AYEahcJhGkQs2',
            '$2a$12$9000F4MxNiiYpFnRcWk31esqMeky30Ulhup9h5lSfb4DQEHeb17L2'),
            v_rol, v_bolum, TRUE, 'AKTIF'
        );

        SET v_id = LAST_INSERT_ID();

        INSERT INTO profiller (kullanici_id)
        VALUES (v_id);

        INSERT INTO giris_guvenligi (kullanici_id)
        VALUES (v_id);

        INSERT INTO sanal_cuzdanlar
        (kullanici_id, bakiye)
        VALUES (v_id, 2000.00);

        INSERT INTO bakiye_hareketleri
        (kullanici_id, islem_turu, tutar,
         onceki_bakiye, sonraki_bakiye,
         aciklama, islem_anahtari)
        VALUES
        (v_id, 'BASLANGIC_BAKIYESI', 2000,
         0, 2000, 'Demo bakiyesi',
         CONCAT('BASLANGIC_',v_id));

        INSERT INTO kullanici_guven_puanlari
        (kullanici_id, guven_puani)
        VALUES (v_id, 70);

        INSERT INTO guven_puani_gecmisi
        (kullanici_id, islem_turu,
         onceki_puan, sonraki_puan,
         puan_degisimi, kaynak_turu,
         aciklama, islem_anahtari)
        VALUES
        (v_id, 'BASLANGIC_PUANI',
         0, 70, 70, 'SISTEM',
         'Demo başlangıç puanı',
         CONCAT('GUVEN_BASLANGIC_',v_id));

        SET i = i + 1;

    END WHILE;

    COMMIT;
END$$

DELIMITER ;

CALL demo_hesap_olustur();

DROP PROCEDURE demo_hesap_olustur;

SELECT kullanici_adi, hesap_durumu
FROM kullanicilar
WHERE kullanici_adi IN ('demo_alici','demo_satici');