package com.kampusdolabi.server.service;

import com.kampusdolabi.server.dto.request.AdminOnayTalepRequest;
import com.kampusdolabi.server.dto.response.AdminOnayResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class AdminOnayService {

    private final JdbcTemplate jdbcTemplate;
    private final AdminYetkiService yetkiService;

    public AdminOnayService(
            JdbcTemplate jdbcTemplate,
            AdminYetkiService yetkiService) {

        this.jdbcTemplate = jdbcTemplate;
        this.yetkiService = yetkiService;
    }

    private record HesapBilgisi(
        String rol,
        String durum,
        boolean dogrulandi
    ) {}

    private HesapBilgisi hesapGetir(int id) {

        var liste = jdbcTemplate.query(
            """
            SELECT r.rol_adi,
                   k.hesap_durumu,
                   k.email_dogrulandi
            FROM kullanicilar k
            JOIN roller r ON r.id = k.rol_id
            WHERE k.id = ?
            FOR UPDATE
            """,
            (rs, rowNum) -> new HesapBilgisi(
                rs.getString("rol_adi"),
                rs.getString("hesap_durumu"),
                rs.getBoolean("email_dogrulandi")
            ),
            id
        );

        if (liste.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Kullanici bulunamadi."
            );
        }

        return liste.getFirst();
    }

    @Transactional
    public void talepOlustur(
            int adminId,
            AdminOnayTalepRequest request) {

        int hedefId = request.hedefKullaniciId();

        if (adminId == hedefId) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Kendiniz hakkinda talep olusturamazsiniz."
            );
        }

        HesapBilgisi admin = hesapGetir(adminId);

        if (!Set.of("ADMIN", "SUPER_ADMIN")
                .contains(admin.rol())
                || !admin.dogrulandi()
                || !"AKTIF".equals(admin.durum())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Yonetici yetkiniz yok."
            );
        }

        var yetkiler = yetkiService.yetkiKodlariniGetir(
            adminId, admin.rol()
        );

        HesapBilgisi hedef = hesapGetir(hedefId);

        String tur = request.talepTuru();

        if ("KALICI_HESAP_KAPATMA".equals(tur)) {

            if (!yetkiler.contains("KULLANICI_KISITLA")
                    || !"STUDENT".equals(hedef.rol())) {

                throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Hesap kapatma talebi olusturulamaz."
                );
            }

            if (request.yeniRol() != null) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Kapatma talebinde rol belirtilmez."
                );
            }

        } else if ("ROL_DEGISIKLIGI".equals(tur)) {

            if (!"SUPER_ADMIN".equals(admin.rol())
                    || !yetkiler.contains("ADMIN_ROL_YONET")) {

                throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Rol degistirme yetkiniz yok."
                );
            }

            if (request.yeniRol() == null
                    || !Set.of(
                        "STUDENT", "ADMIN", "SUPER_ADMIN"
                    ).contains(request.yeniRol())
                    || hedef.rol().equals(request.yeniRol())) {

                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Gecersiz yeni rol."
                );
            }

            if (!hedef.dogrulandi()
                    || !"AKTIF".equals(hedef.durum())) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Hesap rol degisikligine uygun degil."
                );
            }

        } else {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Gecersiz talep turu."
            );
        }

        if ("KAPALI".equals(hedef.durum())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Hesap zaten kapali."
            );
        }

        Integer bekleyen = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM admin_onay_talepleri
            WHERE hedef_kullanici_id = ?
              AND durum = 'BEKLIYOR'
            """,
            Integer.class,
            hedefId
        );

        if (bekleyen != null && bekleyen > 0) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Bu kullanici icin bekleyen talep var."
            );
        }

        jdbcTemplate.update(
            """
            INSERT INTO admin_onay_talepleri
            (
                talep_eden_admin_id,
                hedef_kullanici_id,
                talep_turu,
                talep_detaylari,
                gerekce
            )
            VALUES (
                ?, ?, ?,
                JSON_OBJECT(
                    'eskiRol', ?,
                    'yeniRol', ?,
                    'eskiDurum', ?
                ),
                ?
            )
            """,
            adminId,
            hedefId,
            tur,
            hedef.rol(),
            request.yeniRol(),
            hedef.durum(),
            request.gerekce().trim()
        );
    }

    @Transactional(readOnly = true)
    public List<AdminOnayResponse> talepleriGetir(
            int adminId,
            String rol,
            String durum,
            int sayfa,
            int boyut) {

        if (sayfa < 0 || boyut < 1 || boyut > 100) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Gecersiz sayfalama."
            );
        }

        if (!Set.of(
                "BEKLIYOR",
                "ONAYLANDI",
                "REDDEDILDI",
                "IPTAL_EDILDI"
            ).contains(durum)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Gecersiz talep durumu."
            );
        }

        if (!Set.of("ADMIN", "SUPER_ADMIN").contains(rol)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN
            );
        }

        var yetkiler = yetkiService.yetkiKodlariniGetir(
            adminId, rol
        );

        boolean kapatmaYetkisi =
            "SUPER_ADMIN".equals(rol)
            && yetkiler.contains("KALICI_KAPATMA_ONAYLA");

        boolean rolYetkisi =
            "SUPER_ADMIN".equals(rol)
            && yetkiler.contains("ADMIN_ROL_YONET");

        return jdbcTemplate.query(
            """
            SELECT *
            FROM admin_onay_talepleri
            WHERE durum = ?
              AND (
                  talep_eden_admin_id = ?
                  OR (
                      ? = TRUE
                      AND talep_turu = 'KALICI_HESAP_KAPATMA'
                  )
                  OR (
                      ? = TRUE
                      AND talep_turu = 'ROL_DEGISIKLIGI'
                  )
              )
            ORDER BY id DESC
            LIMIT ? OFFSET ?
            """,
            (rs, rowNum) -> new AdminOnayResponse(
                rs.getLong("id"),
                rs.getInt("talep_eden_admin_id"),
                rs.getInt("hedef_kullanici_id"),
                rs.getString("talep_turu"),
                rs.getString("talep_detaylari"),
                rs.getString("gerekce"),
                rs.getString("durum"),
                rs.getObject(
                    "karar_veren_admin_id",
                    Integer.class),
                rs.getString("karar_aciklamasi"),
                rs.getObject(
                    "olusturma_tarihi",
                    LocalDateTime.class),
                rs.getObject(
                    "karar_tarihi",
                    LocalDateTime.class)
            ),
            durum,
            adminId,
            kapatmaYetkisi,
            rolYetkisi,
            boyut,
            (long) sayfa * boyut
        );
    }
}