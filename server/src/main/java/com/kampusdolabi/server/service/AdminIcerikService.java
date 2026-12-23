package com.kampusdolabi.server.service;

import com.kampusdolabi.server.dto.request.IcerikModerasyonRequest;
import com.kampusdolabi.server.dto.response.*;
import com.kampusdolabi.server.enums.IcerikTuru;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AdminIcerikService {

    private final JdbcTemplate jdbcTemplate;
    private final AdminIslemKayitService kayitService;
    private final AdminYetkiService yetkiService;

    public AdminIcerikService(
            JdbcTemplate jdbcTemplate,
            AdminIslemKayitService kayitService,
            AdminYetkiService yetkiService) {

        this.jdbcTemplate = jdbcTemplate;
        this.kayitService = kayitService;
        this.yetkiService = yetkiService;
    }

    private void yetkiKontrol(
            int adminId, String rol) {

        if (!Set.of("ADMIN", "SUPER_ADMIN")
                .contains(rol)
                || !yetkiService
                    .yetkiKodlariniGetir(adminId, rol)
                    .contains("ICERIK_YONET")) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Icerik yonetimi yetkiniz yok."
            );
        }
    }

    private String temelSorgu(IcerikTuru tur) {

        return """
            SELECT i.id,
                   i.kullanici_id,
                   k.kullanici_adi,
                   %s AS bagli_icerik_id,
                   %s AS baslik,
                   %s AS aciklama,
                   %s AS mevcut_durum,
                   i.admin_gizlendi,
                   i.olusturma_tarihi
            FROM %s i
            JOIN kullanicilar k
                ON k.id = i.kullanici_id
            """.formatted(
                tur.bagliIcerik(),
                tur.baslik(),
                tur.aciklama(),
                tur.durum(),
                tur.tablo()
            );
    }

    private AdminIcerikResponse donustur(
            ResultSet rs,
            IcerikTuru tur) throws SQLException {

        return new AdminIcerikResponse(
            rs.getInt("id"),
            tur.name(),
            rs.getInt("kullanici_id"),
            rs.getString("kullanici_adi"),
            rs.getObject(
                "bagli_icerik_id", Integer.class),
            rs.getString("baslik"),
            rs.getString("aciklama"),
            rs.getString("mevcut_durum"),
            rs.getBoolean("admin_gizlendi"),
            rs.getObject(
                "olusturma_tarihi",
                LocalDateTime.class)
        );
    }

    @Transactional(readOnly = true)
    public List<AdminIcerikResponse> listele(
            int adminId,
            String rol,
            IcerikTuru tur,
            String arama,
            Boolean gizli,
            Integer kullaniciId,
            int sayfa,
            int boyut) {

        yetkiKontrol(adminId, rol);

        if (sayfa < 0 || boyut < 1 || boyut > 100) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Gecersiz sayfalama."
            );
        }

        StringBuilder sql =
            new StringBuilder(temelSorgu(tur));

        sql.append(" WHERE 1 = 1 ");

        List<Object> parametreler =
            new ArrayList<>();

        if (arama != null && !arama.isBlank()) {

            if (arama.length() > 100) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Arama metni cok uzun."
                );
            }

            sql.append(
                " AND (LOCATE(?, COALESCE(" +
                tur.baslik() +
                ", '')) > 0 OR LOCATE(?, COALESCE(" +
                tur.aciklama() +
                ", '')) > 0 OR " +
                "LOCATE(?, k.kullanici_adi) > 0) "
            );

            for (int i = 0; i < 3; i++) {
                parametreler.add(arama.trim());
            }
        }

        if (gizli != null) {
            sql.append(
                " AND i.admin_gizlendi = ? "
            );
            parametreler.add(gizli);
        }

        if (kullaniciId != null) {
            sql.append(
                " AND i.kullanici_id = ? "
            );
            parametreler.add(kullaniciId);
        }

        sql.append(
            " ORDER BY i.id DESC LIMIT ? OFFSET ? "
        );

        parametreler.add(boyut);
        parametreler.add((long) sayfa * boyut);

        return jdbcTemplate.query(
            sql.toString(),
            (rs, rowNum) -> donustur(rs, tur),
            parametreler.toArray()
        );
    }

    private AdminIcerikResponse icerikGetir(
            IcerikTuru tur,
            int id) {

        var liste = jdbcTemplate.query(
            temelSorgu(tur) + " WHERE i.id = ? ",
            (rs, rowNum) -> donustur(rs, tur),
            id
        );

        if (liste.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Icerik bulunamadi."
            );
        }

        return liste.getFirst();
    }

    @Transactional(readOnly = true)
    public AdminIcerikDetayResponse detay(
            int adminId,
            String rol,
            IcerikTuru tur,
            int id) {

        yetkiKontrol(adminId, rol);

        AdminIcerikResponse icerik =
            icerikGetir(tur, id);

        Map<String, Object> ekBilgiler =
            switch (tur) {

                case ILAN ->
                    jdbcTemplate.queryForMap(
                        """
                        SELECT cinsiyet, beden,
                               urun_durumu,
                               kusur_aciklamasi,
                               yorumlar_acik,
                               goruntulenme_sayisi,
                               guncelleme_tarihi
                        FROM ilanlar
                        WHERE id = ?
                        """,
                        id
                    );

                case REELS ->
                    jdbcTemplate.queryForMap(
                        """
                        SELECT dosya_formati,
                               dosya_boyutu,
                               sure_saniye,
                               yorumlar_acik,
                               goruntulenme_sayisi
                        FROM reels
                        WHERE id = ?
                        """,
                        id
                    );

                case ILAN_YORUM, REELS_YORUM ->
                    jdbcTemplate.queryForMap(
                        """
                        SELECT ust_yorum_id,
                               sabitlendi,
                               gizlendi,
                               silindi,
                               duzenleme_tarihi
                        FROM
                        """ + tur.tablo()
                        + " WHERE id = ? ",
                        id
                    );
            };

        List<Map<String, Object>> fotograflar =
            tur == IcerikTuru.ILAN
            ? jdbcTemplate.queryForList(
                """
                SELECT id, dosya_formati,
                       dosya_boyutu, sira,
                       kapak_fotografi,
                       kusur_fotografi
                FROM ilan_fotograflari
                WHERE ilan_id = ?
                ORDER BY sira
                """,
                id
            )
            : List.of();

        return new AdminIcerikDetayResponse(
            icerik,
            ekBilgiler,
            fotograflar
        );
    }

    @Transactional
    public AdminIcerikResponse moderasyon(
            int adminId,
            String rol,
            IcerikTuru tur,
            int id,
            IcerikModerasyonRequest request) {

        yetkiKontrol(adminId, rol);

        if (request.gizle() == null
                || request.gerekce() == null
                || request.gerekce().isBlank()
                || request.gerekce().length() > 1000) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Gecersiz moderasyon istegi."
            );
        }

        var kayitlar = jdbcTemplate.query(
            "SELECT admin_gizlendi FROM "
            + tur.tablo()
            + " WHERE id = ? FOR UPDATE",
            (rs, rowNum) ->
                rs.getBoolean("admin_gizlendi"),
            id
        );

        if (kayitlar.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Icerik bulunamadi."
            );
        }

        boolean eskiGizlilik =
            kayitlar.getFirst();

        boolean yeniGizlilik =
            request.gizle();

        if (eskiGizlilik == yeniGizlilik) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Icerik zaten istenen durumda."
            );
        }

        jdbcTemplate.update(
            "UPDATE " + tur.tablo()
            + " SET admin_gizlendi = ? "
            + "WHERE id = ?",
            yeniGizlilik,
            id
        );

        kayitService.icerikIslemiKaydet(
            adminId,
            tur.name(),
            id,
            eskiGizlilik,
            yeniGizlilik,
            request.gerekce().trim()
        );

        return icerikGetir(tur, id);
    }
}