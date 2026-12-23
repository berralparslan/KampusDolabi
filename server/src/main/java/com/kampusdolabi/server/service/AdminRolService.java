package com.kampusdolabi.server.service;

import com.kampusdolabi.server.dto.request.AdminRolGuncelleRequest;
import com.kampusdolabi.server.dto.response.AdminKullaniciDetayResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

@Service
public class AdminRolService {

    private final JdbcTemplate jdbcTemplate;
    private final AdminIslemKayitService kayitService;
    private final OturumService oturumService;
    private final AdminKullaniciService kullaniciService;

    public AdminRolService(
            JdbcTemplate jdbcTemplate,
            AdminIslemKayitService kayitService,
            OturumService oturumService,
            AdminKullaniciService kullaniciService) {

        this.jdbcTemplate = jdbcTemplate;
        this.kayitService = kayitService;
        this.oturumService = oturumService;
        this.kullaniciService = kullaniciService;
    }

    private record RolBilgisi(
        String rol,
        boolean emailDogrulandi,
        String hesapDurumu
    ) {}

    private RolBilgisi kullaniciGetir(int id) {

        var liste = jdbcTemplate.query(
            """
            SELECT r.rol_adi,
                   k.email_dogrulandi,
                   k.hesap_durumu
            FROM kullanicilar k
            JOIN roller r ON r.id = k.rol_id
            WHERE k.id = ?
            FOR UPDATE
            """,
            (rs, rowNum) -> new RolBilgisi(
                rs.getString("rol_adi"),
                rs.getBoolean("email_dogrulandi"),
                rs.getString("hesap_durumu")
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
    public AdminKullaniciDetayResponse rolGuncelle(
            int adminId,
            int kullaniciId,
            AdminRolGuncelleRequest request) {

        if (adminId == kullaniciId) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Kendi rolunuzu degistiremezsiniz."
            );
        }

        jdbcTemplate.queryForList(
            """
            SELECT id FROM roller
            WHERE rol_adi = 'SUPER_ADMIN'
            FOR UPDATE
            """,
            Integer.class
        );

        RolBilgisi admin = kullaniciGetir(adminId);

        if (!"SUPER_ADMIN".equals(admin.rol())
                || !admin.emailDogrulandi()
                || !"AKTIF".equals(admin.hesapDurumu())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Rol degistirme yetkiniz yok."
            );
        }

        Integer yetki = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM rol_admin_yetkileri ray
            JOIN roller r ON r.id = ray.rol_id
            JOIN admin_yetkileri ay
                ON ay.id = ray.yetki_id
            WHERE r.rol_adi = 'SUPER_ADMIN'
              AND ay.yetki_kodu = 'ADMIN_ROL_YONET'
              AND ay.aktif = TRUE
            """,
            Integer.class
        );

        if (yetki == null || yetki == 0) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Rol yonetimi yetkisi bulunamadi."
            );
        }

        RolBilgisi hedef = kullaniciGetir(kullaniciId);

        String yeniRol = request.yeniRol();
        String eskiRol = hedef.rol();

        if (yeniRol == null || !Set.of(
            "STUDENT", "ADMIN", "SUPER_ADMIN"
        ).contains(yeniRol)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Gecersiz rol."
            );
        }

        if (eskiRol.equals(yeniRol)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Kullanici zaten bu role sahip."
            );
        }

        if (!hedef.emailDogrulandi()
                || !"AKTIF".equals(hedef.hesapDurumu())) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Hesap rol degisikligine uygun degil."
            );
        }

        if ("SUPER_ADMIN".equals(eskiRol)) {

            var aktifAdminler = jdbcTemplate.queryForList(
                """
                SELECT k.id
                FROM kullanicilar k
                JOIN roller r ON r.id = k.rol_id
                WHERE r.rol_adi = 'SUPER_ADMIN'
                  AND k.hesap_durumu = 'AKTIF'
                  AND k.email_dogrulandi = TRUE
                FOR UPDATE
                """,
                Integer.class
            );

            if (aktifAdminler.size() <= 1) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Son SUPER_ADMIN rolu degistirilemez."
                );
            }
        }

        Integer yeniRolId = jdbcTemplate.queryForObject(
            """
            SELECT id FROM roller
            WHERE rol_adi = ?
            """,
            Integer.class,
            yeniRol
        );

        jdbcTemplate.update(
            """
            UPDATE kullanicilar
            SET rol_id = ?
            WHERE id = ?
            """,
            yeniRolId,
            kullaniciId
        );

        oturumService.tumOturumlariKapat(kullaniciId);

        jdbcTemplate.update(
            """
            UPDATE admin_giris_dogrulama
            SET iptal_edildi = TRUE
            WHERE kullanici_id = ?
              AND kullanildi = FALSE
            """,
            kullaniciId
        );

        jdbcTemplate.update(
            """
            UPDATE sifre_sifirlama
            SET iptal_edildi = TRUE
            WHERE kullanici_id = ?
              AND kullanildi = FALSE
            """,
            kullaniciId
        );

        kayitService.rolDegisikligiKaydet(
            adminId,
            kullaniciId,
            eskiRol,
            yeniRol,
            request.gerekce().trim()
        );

        return kullaniciService.kullaniciDetay(
            kullaniciId
        );
    }
}