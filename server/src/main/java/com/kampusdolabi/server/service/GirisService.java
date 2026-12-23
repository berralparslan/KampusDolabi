package com.kampusdolabi.server.service;

import com.kampusdolabi.server.dto.request.GirisRequest;
import com.kampusdolabi.server.dto.response.GirisResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

@Service
public class GirisService {

        private final JdbcTemplate jdbcTemplate;
        private final PasswordEncoder passwordEncoder;
        private final String sahteHash;
        private final OturumService oturumService;
        private final AdminOtpService adminOtpService;

        public GirisService(
                        JdbcTemplate jdbcTemplate,
                        PasswordEncoder passwordEncoder,
                        OturumService oturumService,
                        AdminOtpService adminOtpService) {

                this.jdbcTemplate = jdbcTemplate;
                this.passwordEncoder = passwordEncoder;
                this.oturumService = oturumService;
                this.adminOtpService = adminOtpService;

                this.sahteHash = passwordEncoder.encode(
                                UUID.randomUUID().toString());
        }

        private record KullaniciBilgisi(
                        int id,
                        String kullaniciAdi,
                        String sifreHash,
                        String rol,
                        boolean emailDogrulandi,
                        String hesapDurumu) {
        }

        private record GuvenlikBilgisi(
                        int hataliGiris,
                        boolean kilitli,
                        boolean kilitSuresiDoldu) {
        }

        private GirisResponse basarisiz() {

                return new GirisResponse(
                                false, null, null, null,
                                false, null,
                                "Giris yapilamadi. Bilgilerinizi kontrol edin veya daha sonra tekrar deneyin.");
        }

        @Transactional
        public GirisResponse girisYap(GirisRequest request) {

                String bilgi = request.kullaniciBilgisi()
                                .trim()
                                .toLowerCase(Locale.ROOT);

                if (request.sifre()
                                .getBytes(StandardCharsets.UTF_8).length > 72) {
                        return basarisiz();
                }

                var kullanicilar = jdbcTemplate.query(
                                """
                                                SELECT
                                                    k.id,
                                                    k.kullanici_adi,
                                                    k.sifre_hash,
                                                    r.rol_adi,
                                                    k.email_dogrulandi,
                                                    k.hesap_durumu
                                                FROM kullanicilar k
                                                JOIN roller r ON r.id = k.rol_id
                                                WHERE k.email = ?
                                                   OR k.kullanici_adi = ?
                                                FOR UPDATE
                                                """,
                                (rs, rowNum) -> new KullaniciBilgisi(
                                                rs.getInt("id"),
                                                rs.getString("kullanici_adi"),
                                                rs.getString("sifre_hash"),
                                                rs.getString("rol_adi"),
                                                rs.getBoolean("email_dogrulandi"),
                                                rs.getString("hesap_durumu")),
                                bilgi, bilgi);

                if (kullanicilar.isEmpty()) {
                        passwordEncoder.matches(
                                        request.sifre(), sahteHash);
                        return basarisiz();
                }

                KullaniciBilgisi kullanici = kullanicilar.getFirst();

                GuvenlikBilgisi guvenlik = jdbcTemplate.queryForObject(
                                """
                                                SELECT
                                                    hatali_giris_sayisi,
                                                    COALESCE(
                                                        kilit_bitis_tarihi > NOW(), FALSE
                                                    ) AS kilitli,
                                                    COALESCE(
                                                        kilit_bitis_tarihi <= NOW(), FALSE
                                                    ) AS kilit_suresi_doldu
                                                FROM giris_guvenligi
                                                WHERE kullanici_id = ?
                                                FOR UPDATE
                                                """,
                                (rs, rowNum) -> new GuvenlikBilgisi(
                                                rs.getInt("hatali_giris_sayisi"),
                                                rs.getBoolean("kilitli"),
                                                rs.getBoolean("kilit_suresi_doldu")),
                                kullanici.id());

                if (guvenlik.kilitli()) {
                        passwordEncoder.matches(
                                        request.sifre(), sahteHash);
                        return basarisiz();
                }

                int hataliGiris = guvenlik.hataliGiris();

                if (guvenlik.kilitSuresiDoldu()) {

                        hataliGiris = 0;

                        jdbcTemplate.update(
                                        """
                                                        UPDATE giris_guvenligi
                                                        SET hatali_giris_sayisi = 0,
                                                            kilit_bitis_tarihi = NULL
                                                        WHERE kullanici_id = ?
                                                        """,
                                        kullanici.id());
                }

                boolean sifreDogru = passwordEncoder.matches(
                                request.sifre(),
                                kullanici.sifreHash());

                if (!sifreDogru) {

                        int yeniSayi = hataliGiris + 1;

                        jdbcTemplate.update(
                                        """
                                                        UPDATE giris_guvenligi
                                                        SET hatali_giris_sayisi = ?,
                                                            son_hatali_giris = NOW(),
                                                            kilit_bitis_tarihi =
                                                                CASE
                                                                    WHEN ? >= 5
                                                                    THEN DATE_ADD(
                                                                        NOW(), INTERVAL 15 MINUTE
                                                                    )
                                                                    ELSE NULL
                                                                END
                                                        WHERE kullanici_id = ?
                                                        """,
                                        yeniSayi,
                                        yeniSayi,
                                        kullanici.id());

                        return basarisiz();
                }

                if (!"AKTIF".equals(kullanici.hesapDurumu())
                                && !"KISITLI".equals(kullanici.hesapDurumu())) {
                        return basarisiz();

                }
                if ("ADMIN".equals(kullanici.rol())
                                || "SUPER_ADMIN".equals(kullanici.rol())) {

                        if (!kullanici.emailDogrulandi()
                                        || !"AKTIF".equals(kullanici.hesapDurumu())) {

                                return basarisiz();
                        }

                        String dogrulamaToken = adminOtpService.dogrulamaBaslat(
                                        kullanici.id());

                        if (dogrulamaToken == null) {
                                return basarisiz();
                        }

                        return new GirisResponse(
                                        false,
                                        kullanici.id(),
                                        kullanici.kullaniciAdi(),
                                        kullanici.rol(),
                                        true,
                                        kullanici.hesapDurumu(),
                                        "Yonetici OTP dogrulamasi gereklidir.",
                                        null,
                                        true,
                                        dogrulamaToken);
                }

                jdbcTemplate.update(
                                """
                                                UPDATE giris_guvenligi
                                                SET hatali_giris_sayisi = 0,
                                                    kilit_bitis_tarihi = NULL,
                                                    son_basarili_giris = NOW()
                                                WHERE kullanici_id = ?
                                                """,
                                kullanici.id());

                String mesaj = "Giris bilgileri dogrulandi.";

                if (!kullanici.emailDogrulandi()) {
                        mesaj = "E-posta dogrulamasi gereklidir.";
                } else if ("KISITLI".equals(kullanici.hesapDurumu())) {
                        mesaj = "Hesabiniz kisitli durumdadir.";
                } else if ("ADMIN".equals(kullanici.rol())
                                || "SUPER_ADMIN".equals(kullanici.rol())) {
                        mesaj = "Yonetici ek dogrulamasi gereklidir.";
                }

                String token = null;

                if ("STUDENT".equals(kullanici.rol())) {

                        token = oturumService.oturumOlustur(
                                        kullanici.id(),
                                        request.beniHatirla());

                } else {

                        return new GirisResponse(
                                        false,
                                        kullanici.id(),
                                        kullanici.kullaniciAdi(),
                                        kullanici.rol(),
                                        kullanici.emailDogrulandi(),
                                        kullanici.hesapDurumu(),
                                        "Yonetici ek dogrulamasi gereklidir.",
                                        null);
                }

                return new GirisResponse(
                                true,
                                kullanici.id(),
                                kullanici.kullaniciAdi(),
                                kullanici.rol(),
                                kullanici.emailDogrulandi(),
                                kullanici.hesapDurumu(),
                                mesaj,
                                token);
        }


}