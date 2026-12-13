package com.kampusdolabi.server.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdminYetkiService {

    private final JdbcTemplate jdbcTemplate;

    public AdminYetkiService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Integer> yetkileriGetir(
            int kullaniciId, String rol) {

        return jdbcTemplate.queryForList(
            """
            SELECT DISTINCT ay.id
            FROM rol_admin_yetkileri ray
            JOIN kullanicilar k
                ON k.rol_id = ray.rol_id
            JOIN roller r
                ON r.id = k.rol_id
            JOIN admin_yetkileri ay
                ON ay.id = ray.yetki_id
            WHERE k.id = ?
            AND r.rol_adi = ?
            AND r.rol_adi IN ('ADMIN', 'SUPER_ADMIN')
            AND k.hesap_durumu = 'AKTIF'
            AND k.email_dogrulandi = TRUE
            AND ay.aktif = TRUE
            ORDER BY ay.id
            """,
            Integer.class,
            kullaniciId,
            rol
        );
    }

    public List<String> yetkiKodlariniGetir(
            int kullaniciId, String rol) {

        return jdbcTemplate.queryForList(
            """
            SELECT DISTINCT ay.yetki_kodu
            FROM rol_admin_yetkileri ray
            JOIN kullanicilar k
                ON k.rol_id = ray.rol_id
            JOIN roller r
                ON r.id = k.rol_id
            JOIN admin_yetkileri ay
                ON ay.id = ray.yetki_id
            WHERE k.id = ?
            AND r.rol_adi = ?
            AND r.rol_adi IN ('ADMIN', 'SUPER_ADMIN')
            AND k.hesap_durumu = 'AKTIF'
            AND k.email_dogrulandi = TRUE
            AND ay.aktif = TRUE
            ORDER BY ay.yetki_kodu
            """,
            String.class,
            kullaniciId,
            rol
        );
    }
}