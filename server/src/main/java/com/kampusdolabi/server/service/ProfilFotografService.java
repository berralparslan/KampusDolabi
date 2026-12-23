package com.kampusdolabi.server.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class ProfilFotografService {

    private static final Logger logger =
        LoggerFactory.getLogger(ProfilFotografService.class);

    private final JdbcTemplate jdbcTemplate;
    private final ProfilService profilService;
    private final ProfilFotografStorageService storage;

    public ProfilFotografService(
            JdbcTemplate jdbcTemplate,
            ProfilService profilService,
            ProfilFotografStorageService storage) {

        this.jdbcTemplate = jdbcTemplate;
        this.profilService = profilService;
        this.storage = storage;
    }

    private record FotografBilgisi(String dosyaAdi) {}

    private FotografBilgisi mevcutFotograf(
            Integer kullaniciId) {

        var kayitlar = jdbcTemplate.query(
            """
            SELECT p.profil_fotografi
            FROM profiller p
            JOIN kullanicilar k
                ON k.id = p.kullanici_id
            JOIN roller r
                ON r.id = k.rol_id
            WHERE p.kullanici_id = ?
              AND k.email_dogrulandi = TRUE
              AND k.hesap_durumu = 'AKTIF'
              AND r.rol_adi = 'STUDENT'
            FOR UPDATE
            """,
            (rs, rowNum) -> new FotografBilgisi(
                rs.getString("profil_fotografi")
            ),
            kullaniciId
        );

        if (kayitlar.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Fotograf degistirme yetkiniz yok."
            );
        }

        return kayitlar.getFirst();
    }

    @Transactional
    public void fotografYukle(
            Integer kullaniciId,
            MultipartFile dosya) {

        String eskiDosya =
            mevcutFotograf(kullaniciId).dosyaAdi();

        String yeniDosya = storage.kaydet(dosya);

        TransactionSynchronizationManager
            .registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {
                        guvenliSil(eskiDosya);
                    }

                    @Override
                    public void afterCompletion(int durum) {
                        if (durum == STATUS_ROLLED_BACK) {
                            guvenliSil(yeniDosya);
                        }
                    }
                }
            );

        jdbcTemplate.update(
            """
            UPDATE profiller
            SET profil_fotografi = ?,
                guncelleme_tarihi = NOW()
            WHERE kullanici_id = ?
            """,
            yeniDosya,
            kullaniciId
        );
    }

    @Transactional(readOnly = true)
    public byte[] fotografGetir(
            Integer goruntuleyenId,
            Integer hedefId) {

        var profil = profilService.profilGetir(
            goruntuleyenId, hedefId
        );

        if (profil.profilFotografi() == null) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Fotograf bulunamadi."
            );
        }

        return storage.oku(
            profil.profilFotografi()
        );
    }

    @Transactional
    public void fotografSil(Integer kullaniciId) {

        String eskiDosya =
            mevcutFotograf(kullaniciId).dosyaAdi();

        jdbcTemplate.update(
            """
            UPDATE profiller
            SET profil_fotografi = NULL,
                guncelleme_tarihi = NOW()
            WHERE kullanici_id = ?
            """,
            kullaniciId
        );

        TransactionSynchronizationManager
            .registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {
                        guvenliSil(eskiDosya);
                    }
                }
            );
    }

    private void guvenliSil(String dosyaAdi) {

        try {
            storage.sil(dosyaAdi);

        } catch (RuntimeException e) {
            logger.warn(
                "Profil fotografi temizlenemedi."
            );
        }
    }
}