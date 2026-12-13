package com.kampusdolabi.server.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

@Service
public class HesapKapatmaKontrolService {

    private final JdbcTemplate jdbcTemplate;

    public HesapKapatmaKontrolService(
            JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private void engelle(String mesaj) {
        throw new ResponseStatusException(
            HttpStatus.CONFLICT, mesaj
        );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void finansalKontrolleriYap(int kullaniciId) {

        Integer borc = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM sanal_cuzdanlar
            WHERE kullanici_id = ?
              AND (borc > 0 OR bloke_bakiye > 0)
            """,
            Integer.class,
            kullaniciId
        );

        if (borc != null && borc > 0) {
            engelle("Hesabin borcu veya bloke bakiyesi var.");
        }

        Integer satis = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM satis_siparisleri
            WHERE (alici_id = ? OR satici_id = ?)
              AND durum NOT IN (
                  'TAMAMLANDI',
                  'IPTAL_EDILDI',
                  'IADE_EDILDI',
                  'SURESI_DOLDU'
              )
            """,
            Integer.class,
            kullaniciId,
            kullaniciId
        );

        if (satis != null && satis > 0) {
            engelle("Devam eden satis islemi var.");
        }

        Integer odeme = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM guvenceli_odemeler
            WHERE (odeyen_id = ? OR alici_id = ?)
              AND durum IN ('BLOKE', 'INCELEMEDE')
            """,
            Integer.class,
            kullaniciId,
            kullaniciId
        );

        if (odeme != null && odeme > 0) {
            engelle("Sonuclanmamis guvenceli odeme var.");
        }
    
        Integer takas = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM takas_islemleri ti
            JOIN takas_teklifleri tt
                ON tt.id = ti.takas_teklif_id
            WHERE (
                tt.teklif_eden_id = ?
                OR tt.teklif_alan_id = ?
            )
            AND ti.durum NOT IN (
                'TAMAMLANDI',
                'IPTAL_EDILDI',
                'IADE_EDILDI',
                'SURESI_DOLDU'
            )
            """,
            Integer.class,
            kullaniciId,
            kullaniciId
        );

        if (takas != null && takas > 0) {
            engelle("Devam eden takas islemi var.");
        }

        Integer kiralama = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM kiralama_islemleri ki
            JOIN kiralama_talepleri kt
                ON kt.id = ki.kiralama_talep_id
            WHERE (
                kt.kiralayan_id = ?
                OR kt.kiraya_veren_id = ?
            )
            AND ki.durum NOT IN (
                'TAMAMLANDI',
                'IPTAL_EDILDI',
                'IADE_EDILDI',
                'SURESI_DOLDU'
            )
            """,
            Integer.class,
            kullaniciId,
            kullaniciId
        );

        if (kiralama != null && kiralama > 0) {
            engelle("Devam eden kiralama islemi var.");
        }
}
}