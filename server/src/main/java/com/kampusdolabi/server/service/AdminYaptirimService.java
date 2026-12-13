package com.kampusdolabi.server.service;

import com.kampusdolabi.server.dto.request.KullaniciYaptirimRequest;
import com.kampusdolabi.server.dto.response.YaptirimResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class AdminYaptirimService {

    private final JdbcTemplate jdbcTemplate;
    private final AdminIslemKayitService kayitService;
    private final OturumService oturumService;

    public AdminYaptirimService(
            JdbcTemplate jdbcTemplate,
            AdminIslemKayitService kayitService,
            OturumService oturumService) {

        this.jdbcTemplate = jdbcTemplate;
        this.kayitService = kayitService;
        this.oturumService = oturumService;
    }

    private record HedefBilgisi(
        String rol,
        String hesapDurumu
    ) {}

    private HedefBilgisi hedefiGetir(int kullaniciId) {

        var liste = jdbcTemplate.query(
            """
            SELECT r.rol_adi, k.hesap_durumu
            FROM kullanicilar k
            JOIN roller r ON r.id = k.rol_id
            WHERE k.id = ?
            FOR UPDATE
            """,
            (rs, rowNum) -> new HedefBilgisi(
                rs.getString("rol_adi"),
                rs.getString("hesap_durumu")
            ),
            kullaniciId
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
    public List<YaptirimResponse> yaptirimUygula(
            int adminId,
            int kullaniciId,
            KullaniciYaptirimRequest request) {

        if (adminId == kullaniciId) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Kendinize yaptirim uygulayamazsiniz."
            );
        }

        HedefBilgisi hedef = hedefiGetir(kullaniciId);

        if (!"STUDENT".equals(hedef.rol())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Bu islem yalnizca ogrenci hesaplari icindir."
            );
        }

        if ("KAPALI".equals(hedef.hesapDurumu())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Hesap zaten kapali."
            );
        }

        String tur = request.yaptirimTuru();
        Integer sure = request.sureGun();

        if (!Set.of(
                "UYARI",
                "ISLEM_KISITLAMASI",
                "HESAP_ASKIYA_ALMA"
            ).contains(tur)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Gecersiz yaptirim turu."
            );
        }

        if ("UYARI".equals(tur)) {

            if (sure != null) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Uyari icin sure girilemez."
                );
            }

        } else if (sure == null ||
                   !Set.of(1, 3, 7, 15, 30).contains(sure)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Gecersiz yaptirim suresi."
            );
        }

        if (!"UYARI".equals(tur) &&
            !"AKTIF".equals(hedef.hesapDurumu())) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Mevcut hesap yaptirimi once incelenmelidir."
            );
        }

        LocalDateTime baslangic =
            jdbcTemplate.queryForObject(
                "SELECT NOW()",
                LocalDateTime.class
            );

        LocalDateTime bitis = sure == null
            ? null
            : baslangic.plusDays(sure);

        jdbcTemplate.update(
            """
            INSERT INTO kullanici_yaptirimlari
            (
                kullanici_id,
                sikayet_karar_id,
                uygulayan_admin_id,
                yaptirim_turu,
                sure_gun,
                neden,
                baslangic_tarihi,
                bitis_tarihi,
                durum
            )
            VALUES (?, NULL, ?, ?, ?, ?, ?, ?, ?)
            """,
            kullaniciId,
            adminId,
            tur,
            sure,
            request.neden().trim(),
            baslangic,
            bitis,
            "UYARI".equals(tur)
                ? "TAMAMLANDI"
                : "AKTIF"
        );

        String yeniDurum = switch (tur) {
            case "ISLEM_KISITLAMASI" -> "KISITLI";
            case "HESAP_ASKIYA_ALMA" -> "ASKIDA";
            default -> hedef.hesapDurumu();
        };

        if (!yeniDurum.equals(hedef.hesapDurumu())) {

            jdbcTemplate.update(
                """
                UPDATE kullanicilar
                SET hesap_durumu = ?
                WHERE id = ?
                """,
                yeniDurum,
                kullaniciId
            );

            oturumService.tumOturumlariKapat(
                kullaniciId
            );
        }

        kayitService.kullaniciIslemiKaydet(
            adminId,
            kullaniciId,
            tur,
            hedef.hesapDurumu(),
            yeniDurum,
            request.neden().trim()
        );

        return yaptirimlariGetir(kullaniciId);
    }

    @Transactional(readOnly = true)
    public List<YaptirimResponse> yaptirimlariGetir(
            int kullaniciId) {

        return jdbcTemplate.query(
            """
            SELECT id, kullanici_id,
                   uygulayan_admin_id,
                   yaptirim_turu, sure_gun,
                   neden, baslangic_tarihi,
                   bitis_tarihi, durum
            FROM kullanici_yaptirimlari
            WHERE kullanici_id = ?
            ORDER BY id DESC
            """,
            (rs, rowNum) -> new YaptirimResponse(
                rs.getLong("id"),
                rs.getInt("kullanici_id"),
                rs.getInt("uygulayan_admin_id"),
                rs.getString("yaptirim_turu"),
                rs.getObject("sure_gun", Integer.class),
                rs.getString("neden"),
                rs.getObject(
                    "baslangic_tarihi",
                    LocalDateTime.class),
                rs.getObject(
                    "bitis_tarihi",
                    LocalDateTime.class),
                rs.getString("durum")
            ),
            kullaniciId
        );
    }

    @Transactional
    public List<YaptirimResponse> yaptirimKaldir(
            int adminId,
            int kullaniciId,
            long yaptirimId,
            String gerekce) {

        if (adminId == kullaniciId) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Kendi yaptiriminizi kaldiramazsiniz."
            );
        }

        HedefBilgisi hedef = hedefiGetir(kullaniciId);

        if (!"STUDENT".equals(hedef.rol())
                || "KAPALI".equals(hedef.hesapDurumu())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Bu hesap icin islem yapilamaz."
            );
        }

        int sonuc = jdbcTemplate.update(
            """
            UPDATE kullanici_yaptirimlari
            SET durum = 'IPTAL_EDILDI'
            WHERE id = ?
              AND kullanici_id = ?
              AND durum = 'AKTIF'
              AND sikayet_karar_id IS NULL
              AND yaptirim_turu IN (
                  'ISLEM_KISITLAMASI',
                  'HESAP_ASKIYA_ALMA'
              )
            """,
            yaptirimId,
            kullaniciId
        );

        if (sonuc != 1) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Kaldirilabilir yaptirim bulunamadi."
            );
        }

        String yeniDurum =
            hesapDurumunuHesapla(kullaniciId);

        hesapDurumunuGuncelle(
            kullaniciId,
            hedef.hesapDurumu(),
            yeniDurum
        );

        kayitService.kullaniciIslemiKaydet(
            adminId,
            kullaniciId,
            "YAPTIRIM_KALDIRMA",
            hedef.hesapDurumu(),
            yeniDurum,
            "Yaptirim ID: " + yaptirimId
                + " - " + gerekce.trim()
        );

        return yaptirimlariGetir(kullaniciId);
    }

    private String hesapDurumunuHesapla(
            int kullaniciId) {

        return jdbcTemplate.queryForObject(
            """
            SELECT CASE
                WHEN EXISTS (
                    SELECT 1
                    FROM kullanici_yaptirimlari
                    WHERE kullanici_id = ?
                      AND durum = 'AKTIF'
                      AND yaptirim_turu = 'KALICI_KAPATMA'
                ) THEN 'KAPALI'
                WHEN EXISTS (
                    SELECT 1
                    FROM kullanici_yaptirimlari
                    WHERE kullanici_id = ?
                      AND durum = 'AKTIF'
                      AND yaptirim_turu = 'HESAP_ASKIYA_ALMA'
                      AND baslangic_tarihi <= NOW()
                      AND bitis_tarihi > NOW()
                ) THEN 'ASKIDA'
                WHEN EXISTS (
                    SELECT 1
                    FROM kullanici_yaptirimlari
                    WHERE kullanici_id = ?
                      AND durum = 'AKTIF'
                      AND yaptirim_turu = 'ISLEM_KISITLAMASI'
                      AND baslangic_tarihi <= NOW()
                      AND bitis_tarihi > NOW()
                ) THEN 'KISITLI'
                ELSE 'AKTIF'
            END
            """,
            String.class,
            kullaniciId,
            kullaniciId,
            kullaniciId
        );
    }

    private void hesapDurumunuGuncelle(
            int kullaniciId,
            String eskiDurum,
            String yeniDurum) {

        if (!eskiDurum.equals(yeniDurum)) {

            jdbcTemplate.update(
                """
                UPDATE kullanicilar
                SET hesap_durumu = ?
                WHERE id = ?
                """,
                yeniDurum,
                kullaniciId
            );

            oturumService.tumOturumlariKapat(
                kullaniciId
            );
        }
    }

    @Transactional
    public void suresiDolanYaptirimlariBitir(
            int kullaniciId) {

        HedefBilgisi hedef = hedefiGetir(kullaniciId);

        if (!"STUDENT".equals(hedef.rol())) {
            return;
        }

        int tamamlanan = jdbcTemplate.update(
            """
            UPDATE kullanici_yaptirimlari
            SET durum = 'TAMAMLANDI'
            WHERE kullanici_id = ?
              AND durum = 'AKTIF'
              AND yaptirim_turu IN (
                  'ISLEM_KISITLAMASI',
                  'HESAP_ASKIYA_ALMA'
              )
              AND bitis_tarihi <= NOW()
            """,
            kullaniciId
        );

        if (tamamlanan > 0 &&
                Set.of("KISITLI", "ASKIDA")
                    .contains(hedef.hesapDurumu())) {

            String yeniDurum =
                hesapDurumunuHesapla(kullaniciId);

            hesapDurumunuGuncelle(
                kullaniciId,
                hedef.hesapDurumu(),
                yeniDurum
            );
        }
    }
}