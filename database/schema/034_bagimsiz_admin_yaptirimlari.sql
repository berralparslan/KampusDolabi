USE kampus_dolabi;

-- Sikayet kararindan bagimsiz admin yaptirimlari
ALTER TABLE kullanici_yaptirimlari
MODIFY COLUMN sikayet_karar_id BIGINT NULL;