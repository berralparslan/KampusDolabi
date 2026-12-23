package com.kampusdolabi.server.service;

import com.kampusdolabi.server.util.TokenUtil;
import com.kampusdolabi.server.dto.response.OturumResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OturumService {

    private final JdbcTemplate jdbcTemplate;

    public OturumService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public String oturumOlustur(
            int kullaniciId, boolean beniHatirla) {

        String token = TokenUtil.tokenUret();
        String hash = TokenUtil.hashle(token);

        String rol = jdbcTemplate.queryForObject(
            """
            SELECT r.rol_adi
            FROM kullanicilar k
            JOIN roller r ON r.id = k.rol_id
            WHERE k.id = ?
            """,
            String.class,
            kullaniciId
        );

        if (!"STUDENT".equals(rol)) {
            beniHatirla = false;
        }

        int saat = beniHatirla ? 720 : 24;

        jdbcTemplate.update(
                """
                        INSERT INTO oturumlar
                        (
                            kullanici_id,
                            oturum_rolu,
                            token_hash,
                            beni_hatirla,
                            olusturma_tarihi,
                            son_erisim_tarihi,
                            son_gecerlilik_tarihi,
                            iptal_edildi
                        )
                        VALUES (
                ?, ?, ?, ?, NOW(), NOW(),
                            DATE_ADD(NOW(), INTERVAL ? HOUR),
                            FALSE
                        )
                        """,
                kullaniciId,
                rol,
                hash,
                beniHatirla,
                saat);

        return token;
    }

    @Transactional
    public OturumResponse oturumDogrula(String token) {

        if (token == null
                || !token.matches("^[A-Za-z0-9_-]{43}$")) {
            return null;
        }

        String hash = TokenUtil.hashle(token);

        var oturumlar = jdbcTemplate.query(
                """
                                    SELECT
                                        o.id AS oturum_id,
                                        k.id AS kullanici_id,
                                        k.kullanici_adi,
                                        r.rol_adi,
                                        k.email_dogrulandi,
                                        k.hesap_durumu,
                                        o.beni_hatirla,
                                        o.son_gecerlilik_tarihi
                                    FROM oturumlar o
                                    JOIN kullanicilar k
                                        ON k.id = o.kullanici_id
                                    JOIN roller r
                                        ON r.id = k.rol_id
                                    WHERE o.token_hash = ?
                                    AND o.oturum_rolu = r.rol_adi
            AND o.iptal_edildi = FALSE
                                    AND o.son_gecerlilik_tarihi > NOW()
                                    AND k.hesap_durumu IN ('AKTIF', 'KISITLI')
                                    AND (
                            r.rol_adi = 'STUDENT'
                            OR (
                                r.rol_adi IN ('ADMIN', 'SUPER_ADMIN')
                                AND k.email_dogrulandi = TRUE
                                AND k.hesap_durumu = 'AKTIF'
                                AND o.beni_hatirla = FALSE
                            )
                        )
                                    """,
                (rs, rowNum) -> new OturumResponse(
                        rs.getInt("oturum_id"),
                        rs.getInt("kullanici_id"),
                        rs.getString("kullanici_adi"),
                        rs.getString("rol_adi"),
                        rs.getBoolean("email_dogrulandi"),
                        rs.getString("hesap_durumu"),
                        rs.getBoolean("beni_hatirla"),
                        rs.getString("son_gecerlilik_tarihi")),
                hash);

        if (oturumlar.isEmpty()) {
            return null;
        }

        OturumResponse oturum = oturumlar.getFirst();

        jdbcTemplate.update(
                """
                        UPDATE oturumlar
                        SET son_erisim_tarihi = NOW()
                        WHERE id = ?
                        AND iptal_edildi = FALSE
                        AND son_gecerlilik_tarihi > NOW()
                        """,
                oturum.oturumId());

        return oturum;
    }

    @Transactional
    public void oturumKapat(
            int oturumId, int kullaniciId) {

        jdbcTemplate.update(
                """
                        UPDATE oturumlar
                        SET iptal_edildi = TRUE
                        WHERE id = ?
                        AND kullanici_id = ?
                        """,
                oturumId,
                kullaniciId);
    }

    @Transactional
    public void tumOturumlariKapat(int kullaniciId) {

        jdbcTemplate.update(
                """
                        UPDATE oturumlar
                        SET iptal_edildi = TRUE
                        WHERE kullanici_id = ?
                        AND iptal_edildi = FALSE
                        """,
                kullaniciId);
    }
}