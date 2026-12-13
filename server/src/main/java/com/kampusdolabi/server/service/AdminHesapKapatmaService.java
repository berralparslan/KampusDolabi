package com.kampusdolabi.server.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminHesapKapatmaService {

    private final JdbcTemplate jdbcTemplate;
    private final HesapKapatmaKontrolService kontrolService;
    private final AdminIslemKayitService kayitService;
    private final OturumService oturumService;

    public AdminHesapKapatmaService(
            JdbcTemplate jdbcTemplate,
            HesapKapatmaKontrolService kontrolService,
            AdminIslemKayitService kayitService,
            OturumService oturumService) {

        this.jdbcTemplate = jdbcTemplate;
        this.kontrolService = kontrolService;
        this.kayitService = kayitService;
        this.oturumService = oturumService;
    }

    private record Hesap(
        String rol,
        String durum
    ) {}

    @Transactional(propagation = Propagation.MANDATORY)
    public void hesapKapat(
            int adminId,
            int kullaniciId,
            String gerekce) {

        if (adminId == kullaniciId) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN
            );
        }

        var hesaplar = jdbcTemplate.query(
            """
            SELECT r.rol_adi, k.hesap_durumu
            FROM kullanicilar k
            JOIN roller r ON r.id = k.rol_id
            WHERE k.id = ?
            FOR UPDATE
            """,
            (rs, rowNum) -> new Hesap(
                rs.getString("rol_adi"),
                rs.getString("hesap_durumu")
            ),
            kullaniciId
        );

        if (hesaplar.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND
            );
        }

        Hesap hesap = hesaplar.getFirst();

        if (!"STUDENT".equals(hesap.rol())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Yonetici hesaplari bu yolla kapatilamaz."
            );
        }

        if ("KAPALI".equals(hesap.durum())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Hesap zaten kapali."
            );
        }

        kontrolService.finansalKontrolleriYap(
            kullaniciId
        );

        jdbcTemplate.update(
            """
            UPDATE kullanicilar
            SET hesap_durumu = 'KAPALI'
            WHERE id = ?
            """,
            kullaniciId
        );

        jdbcTemplate.update(
            """
            INSERT INTO kullanici_yaptirimlari
            (
                kullanici_id,
                sikayet_karar_id,
                uygulayan_admin_id,
                yaptirim_turu,
                neden,
                durum
            )
            VALUES (
                ?, NULL, ?,
                'KALICI_KAPATMA',
                ?, 'AKTIF'
            )
            """,
            kullaniciId,
            adminId,
            gerekce
        );

        oturumService.tumOturumlariKapat(kullaniciId);

        jdbcTemplate.update(
            """
            UPDATE sifre_sifirlama
            SET iptal_edildi = TRUE
            WHERE kullanici_id = ?
              AND kullanildi = FALSE
            """,
            kullaniciId
        );

        jdbcTemplate.update(
            """
            UPDATE admin_giris_dogrulama
            SET iptal_edildi = TRUE
            WHERE kullanici_id = ?
              AND kullanildi = FALSE
            """,
            kullaniciId
        );

        kayitService.kullaniciIslemiKaydet(
            adminId,
            kullaniciId,
            "KALICI_HESAP_KAPATMA",
            hesap.durum(),
            "KAPALI",
            gerekce
        );
    }
}