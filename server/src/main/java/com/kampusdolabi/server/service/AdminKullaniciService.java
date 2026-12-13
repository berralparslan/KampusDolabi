package com.kampusdolabi.server.service;

import com.kampusdolabi.server.dto.response.*;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.ArrayList;

@Service
public class AdminKullaniciService {

    private final JdbcTemplate jdbcTemplate;

    public AdminKullaniciService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String TEMEL_SORGU = """
        SELECT k.id, k.ad, k.soyad,
               k.kullanici_adi, k.email,
               r.rol_adi, k.hesap_durumu,
               k.email_dogrulandi,
               k.olusturma_tarihi,
               f.ad AS fakulte,
               b.ad AS bolum,
               g.guven_puani
        FROM kullanicilar k
        JOIN roller r ON r.id = k.rol_id
        LEFT JOIN bolumler b ON b.id = k.bolum_id
        LEFT JOIN fakulteler f ON f.id = b.fakulte_id
        LEFT JOIN kullanici_guven_puanlari g
            ON g.kullanici_id = k.id
        """;

    private AdminKullaniciResponse donustur(
            ResultSet rs) throws SQLException {

        return new AdminKullaniciResponse(
            rs.getInt("id"),
            rs.getString("ad"),
            rs.getString("soyad"),
            rs.getString("kullanici_adi"),
            rs.getString("email"),
            rs.getString("rol_adi"),
            rs.getString("hesap_durumu"),
            rs.getBoolean("email_dogrulandi"),
            rs.getString("fakulte"),
            rs.getString("bolum"),
            rs.getObject("guven_puani", Integer.class),
            rs.getObject(
                "olusturma_tarihi", LocalDateTime.class)
        );
    }

    @Transactional(readOnly = true)
    public List<AdminKullaniciResponse> kullanicilariGetir(
            String arama,
            String durum,
            String rol,
            int sayfa,
            int boyut) {

        if (sayfa < 0 || boyut < 1 || boyut > 100) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Gecersiz sayfalama degeri."
            );
        }

        StringBuilder sql = new StringBuilder(TEMEL_SORGU);
        sql.append(" WHERE 1 = 1 ");

        List<Object> parametreler = new ArrayList<>();

        if (arama != null && !arama.isBlank()) {

            if (arama.length() > 100) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Arama metni cok uzun."
                );
            }

            String deger = arama.trim();

            sql.append("""
                AND (
                    LOCATE(?, k.kullanici_adi) > 0
                    OR LOCATE(?, k.email) > 0
                    OR LOCATE(?, k.ad) > 0
                    OR LOCATE(?, k.soyad) > 0
                )
                """);

            for (int i = 0; i < 4; i++) {
                parametreler.add(deger);
            }
        }

        if (durum != null && !durum.isBlank()) {

            if (!Set.of(
                "AKTIF", "KISITLI", "ASKIDA", "KAPALI"
            ).contains(durum)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Gecersiz hesap durumu."
                );
            }

            sql.append(" AND k.hesap_durumu = ? ");
            parametreler.add(durum);
        }

        if (rol != null && !rol.isBlank()) {

            if (!Set.of(
                "STUDENT", "ADMIN", "SUPER_ADMIN"
            ).contains(rol)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Gecersiz kullanici rolu."
                );
            }

            sql.append(" AND r.rol_adi = ? ");
            parametreler.add(rol);
        }

        sql.append(" ORDER BY k.id DESC LIMIT ? OFFSET ? ");

        parametreler.add(boyut);
        parametreler.add((long) sayfa * boyut);

        return jdbcTemplate.query(
            sql.toString(),
            (rs, rowNum) -> donustur(rs),
            parametreler.toArray()
        );
    }

    @Transactional(readOnly = true)
    public AdminKullaniciDetayResponse kullaniciDetay(
            Integer kullaniciId) {

        var liste = jdbcTemplate.query(
            TEMEL_SORGU + " WHERE k.id = ? ",
            (rs, rowNum) -> donustur(rs),
            kullaniciId
        );

        if (liste.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Kullanici bulunamadi."
            );
        }

        var guvenlik = jdbcTemplate.query(
            """
            SELECT hatali_giris_sayisi,
                   kilit_bitis_tarihi,
                   son_basarili_giris
            FROM giris_guvenligi
            WHERE kullanici_id = ?
            """,
            (rs, rowNum) -> new Object[] {
                rs.getInt("hatali_giris_sayisi"),
                rs.getObject(
                    "kilit_bitis_tarihi",
                    LocalDateTime.class),
                rs.getObject(
                    "son_basarili_giris",
                    LocalDateTime.class)
            },
            kullaniciId
        );

        Integer yaptirimSayisi = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM kullanici_yaptirimlari
            WHERE kullanici_id = ?
            AND durum = 'AKTIF'
            AND baslangic_tarihi <= NOW()
            AND (
                bitis_tarihi IS NULL
                OR bitis_tarihi > NOW()
            )
            """,
            Integer.class,
            kullaniciId
        );

        Object[] bilgi = guvenlik.isEmpty()
            ? new Object[] {null, null, null}
            : guvenlik.getFirst();

        return new AdminKullaniciDetayResponse(
            liste.getFirst(),
            (Integer) bilgi[0],
            (LocalDateTime) bilgi[1],
            (LocalDateTime) bilgi[2],
            yaptirimSayisi
        );
    }
}