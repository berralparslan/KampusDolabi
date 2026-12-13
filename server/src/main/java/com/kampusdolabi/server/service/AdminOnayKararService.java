package com.kampusdolabi.server.service;

import com.kampusdolabi.server.dto.request.AdminOnayKararRequest;
import com.kampusdolabi.server.dto.request.AdminRolGuncelleRequest;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

@Service
public class AdminOnayKararService {

    private final JdbcTemplate jdbcTemplate;
    private final AdminYetkiService yetkiService;
    private final AdminRolService rolService;
    private final AdminHesapKapatmaService kapatmaService;

    public AdminOnayKararService(
            JdbcTemplate jdbcTemplate,
            AdminYetkiService yetkiService,
            AdminRolService rolService,
            AdminHesapKapatmaService kapatmaService) {

        this.jdbcTemplate = jdbcTemplate;
        this.yetkiService = yetkiService;
        this.rolService = rolService;
        this.kapatmaService = kapatmaService;
    }

    private record Talep(
        int talepEdenId,
        int hedefId,
        String tur,
        String durum,
        String eskiRol,
        String yeniRol,
        String eskiDurum,
        String gerekce
    ) {}

    private record Hesap(
        String rol,
        String durum,
        boolean dogrulandi
    ) {}

    private Hesap hesapGetir(int id) {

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
            (rs, rowNum) -> new Hesap(
                rs.getString("rol_adi"),
                rs.getString("hesap_durumu"),
                rs.getBoolean("email_dogrulandi")
            ),
            id
        );

        if (liste.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND
            );
        }

        return liste.getFirst();
    }

    @Transactional
    public void kararVer(
            int adminId,
            long talepId,
            AdminOnayKararRequest request) {

        jdbcTemplate.queryForList(
            """
            SELECT id FROM roller
            WHERE rol_adi = 'SUPER_ADMIN'
            FOR UPDATE
            """,
            Integer.class
        );

        Hesap admin = hesapGetir(adminId);

        if (!"SUPER_ADMIN".equals(admin.rol())
                || !admin.dogrulandi()
                || !"AKTIF".equals(admin.durum())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN
            );
        }

        var talepler = jdbcTemplate.query(
            """
            SELECT
                talep_eden_admin_id,
                hedef_kullanici_id,
                talep_turu,
                durum,
                JSON_UNQUOTE(
                    JSON_EXTRACT(
                        talep_detaylari, '$.eskiRol'
                    )
                ) AS eski_rol,
                JSON_UNQUOTE(
                    JSON_EXTRACT(
                        talep_detaylari, '$.yeniRol'
                    )
                ) AS yeni_rol,
                JSON_UNQUOTE(
                    JSON_EXTRACT(
                        talep_detaylari, '$.eskiDurum'
                    )
                ) AS eski_durum,
                gerekce
            FROM admin_onay_talepleri
            WHERE id = ?
            FOR UPDATE
            """,
            (rs, rowNum) -> new Talep(
                rs.getInt("talep_eden_admin_id"),
                rs.getInt("hedef_kullanici_id"),
                rs.getString("talep_turu"),
                rs.getString("durum"),
                rs.getString("eski_rol"),
                rs.getString("yeni_rol"),
                rs.getString("eski_durum"),
                rs.getString("gerekce")
            ),
            talepId
        );

        if (talepler.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Talep bulunamadi."
            );
        }

        Talep talep = talepler.getFirst();

        if (adminId == talep.talepEdenId()
                || adminId == talep.hedefId()) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Bu talep hakkinda karar veremezsiniz."
            );
        }

        if (!"BEKLIYOR".equals(talep.durum())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Talep daha once sonuclanmis."
            );
        }

        String gerekliYetki = switch (talep.tur()) {
            case "ROL_DEGISIKLIGI" ->
                "ADMIN_ROL_YONET";
            case "KALICI_HESAP_KAPATMA" ->
                "KALICI_KAPATMA_ONAYLA";
            default -> throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST
            );
        };

        var yetkiler = yetkiService.yetkiKodlariniGetir(
            adminId, admin.rol()
        );

        if (!yetkiler.contains(gerekliYetki)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN
            );
        }

        String karar = request.karar();

        if (!Set.of(
                "ONAYLANDI", "REDDEDILDI"
            ).contains(karar)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST
            );
        }

        if ("ONAYLANDI".equals(karar)) {

            Hesap talepEden =
                hesapGetir(talep.talepEdenId());

            if (!talepEden.dogrulandi()
                    || !"AKTIF".equals(talepEden.durum())
                    || !Set.of("ADMIN", "SUPER_ADMIN")
                        .contains(talepEden.rol())) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Talep eden yonetici artik yetkili degil."
                );
            }

            var talepEdenYetkileri =
                yetkiService.yetkiKodlariniGetir(
                    talep.talepEdenId(),
                    talepEden.rol()
                );

            String talepYetkisi =
                "ROL_DEGISIKLIGI".equals(talep.tur())
                    ? "ADMIN_ROL_YONET"
                    : "KULLANICI_KISITLA";

            if (!talepEdenYetkileri.contains(talepYetkisi)
                    || ("ROL_DEGISIKLIGI".equals(talep.tur())
                        && !"SUPER_ADMIN".equals(
                            talepEden.rol()))) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Talep eden yoneticinin yetkisi degismis."
                );
            }

            Hesap hedef = hesapGetir(talep.hedefId());

            if (!hedef.rol().equals(talep.eskiRol())
                    || !hedef.durum().equals(
                        talep.eskiDurum())) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Hedef hesap degismis. Yeni talep gerekli."
                );
            }

            String gerekce =
                "Onay talebi #" + talepId
                + ": " + request.aciklama().trim();

            if ("ROL_DEGISIKLIGI".equals(talep.tur())) {

                rolService.rolGuncelle(
                    adminId,
                    talep.hedefId(),
                    new AdminRolGuncelleRequest(
                        talep.yeniRol(),
                        gerekce
                    )
                );

            } else {

                kapatmaService.hesapKapat(
                    adminId,
                    talep.hedefId(),
                    gerekce.substring(
                        0, Math.min(gerekce.length(), 1000)
                    )
                );
            }
        }

        jdbcTemplate.update(
            """
            UPDATE admin_onay_talepleri
            SET durum = ?,
                karar_veren_admin_id = ?,
                karar_aciklamasi = ?,
                karar_tarihi = NOW()
            WHERE id = ?
            """,
            karar,
            adminId,
            request.aciklama().trim(),
            talepId
        );

        jdbcTemplate.update(
            """
            INSERT INTO admin_islem_kayitlari
            (
                admin_id,
                islem_turu,
                hedef_turu,
                hedef_id,
                onceki_deger,
                sonraki_deger,
                aciklama
            )
            VALUES (
                ?, 'ONAY_TALEBI_KARARI',
                'ONAY_TALEBI', ?,
                JSON_OBJECT('durum', 'BEKLIYOR'),
                JSON_OBJECT('durum', ?),
                ?
            )
            """,
            adminId,
            talepId,
            karar,
            request.aciklama().trim()
        );
    }
}