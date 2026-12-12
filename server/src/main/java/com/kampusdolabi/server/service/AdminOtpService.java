package com.kampusdolabi.server.service;

import com.kampusdolabi.server.dto.request.AdminOtpRequest;
import com.kampusdolabi.server.dto.response.AdminOtpResponse;
import com.kampusdolabi.server.util.OtpUtil;
import com.kampusdolabi.server.util.TokenUtil;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminOtpService {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final OturumService oturumService;

    public AdminOtpService(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            MailService mailService,
            OturumService oturumService) {

        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
        this.oturumService = oturumService;
    }

    private record AdminBilgisi(
        int id,
        String kullaniciAdi,
        String email,
        String rol
    ) {}

    private record KodBilgisi(
        int id,
        String hash,
        int denemeSayisi
    ) {}

    private AdminBilgisi adminBul(int kullaniciId) {

        var liste = jdbcTemplate.query(
            """
            SELECT k.id, k.kullanici_adi,
                   k.email, r.rol_adi
            FROM kullanicilar k
            JOIN roller r ON r.id = k.rol_id
            WHERE k.id = ?
            AND r.rol_adi IN ('ADMIN', 'SUPER_ADMIN')
            AND k.hesap_durumu = 'AKTIF'
            AND k.email_dogrulandi = TRUE
            FOR UPDATE
            """,
            (rs, rowNum) -> new AdminBilgisi(
                rs.getInt("id"),
                rs.getString("kullanici_adi"),
                rs.getString("email"),
                rs.getString("rol_adi")
            ),
            kullaniciId
        );

        return liste.isEmpty() ? null : liste.getFirst();
    }

    @Transactional
    public String dogrulamaBaslat(int kullaniciId) {

        AdminBilgisi admin = adminBul(kullaniciId);

        if (admin == null) {
            return null;
        }

        Integer sonDakika = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM admin_giris_dogrulama
            WHERE kullanici_id = ?
            AND olusturma_tarihi >
                DATE_SUB(NOW(), INTERVAL 60 SECOND)
            """,
            Integer.class,
            kullaniciId
        );

        Integer sonSaat = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM admin_giris_dogrulama
            WHERE kullanici_id = ?
            AND olusturma_tarihi >
                DATE_SUB(NOW(), INTERVAL 1 HOUR)
            """,
            Integer.class,
            kullaniciId
        );

        if (sonDakika > 0 || sonSaat >= 5) {
            return null;
        }

        jdbcTemplate.update(
            """
            UPDATE admin_giris_dogrulama
            SET iptal_edildi = TRUE
            WHERE kullanici_id = ?
            AND kullanildi = FALSE
            AND iptal_edildi = FALSE
            """,
            kullaniciId
        );

        String dogrulamaToken = TokenUtil.tokenUret();

        String tokenHash =
                TokenUtil.hashle(dogrulamaToken);

        String kod = OtpUtil.kodUret();

        String kodHash = passwordEncoder.encode(kod);

        jdbcTemplate.update(
            """
            INSERT INTO admin_giris_dogrulama
            (
                kullanici_id,
                dogrulama_token_hash,
                kod_hash,
                son_gecerlilik_tarihi
            )
            VALUES (
                ?, ?, ?,
                DATE_ADD(NOW(), INTERVAL 5 MINUTE)
            )
            """,
            kullaniciId,
            tokenHash,
            kodHash
        );

        mailService.adminGirisKoduGonder(
            admin.email(), kod
        );

        return dogrulamaToken;
    }

    private AdminOtpResponse basarisiz() {

        return new AdminOtpResponse(
            false, null, null, null,
            "Yonetici dogrulamasi basarisiz.",
            null
        );
    }

    @Transactional
    public AdminOtpResponse dogrula(
            AdminOtpRequest request) {

        String tokenHash =
                TokenUtil.hashle(
                    request.dogrulamaToken());

        var kullaniciIdleri = jdbcTemplate.query(
            """
            SELECT kullanici_id
            FROM admin_giris_dogrulama
            WHERE dogrulama_token_hash = ?
            """,
            (rs, rowNum) ->
                rs.getInt("kullanici_id"),
            tokenHash
        );

        if (kullaniciIdleri.isEmpty()) {
            return basarisiz();
        }

        int kullaniciId = kullaniciIdleri.getFirst();

        AdminBilgisi admin = adminBul(kullaniciId);

        if (admin == null) {
            return basarisiz();
        }

        Integer kilitli = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM giris_guvenligi
            WHERE kullanici_id = ?
            AND kilit_bitis_tarihi > NOW()
            """,
            Integer.class,
            kullaniciId
        );

        if (kilitli > 0) {
            return basarisiz();
        }

        var kodlar = jdbcTemplate.query(
            """
            SELECT id, kod_hash, deneme_sayisi
            FROM admin_giris_dogrulama
            WHERE dogrulama_token_hash = ?
            AND kullanici_id = ?
            AND kullanildi = FALSE
            AND iptal_edildi = FALSE
            AND deneme_sayisi < 3
            AND son_gecerlilik_tarihi > NOW()
            FOR UPDATE
            """,
            (rs, rowNum) -> new KodBilgisi(
                rs.getInt("id"),
                rs.getString("kod_hash"),
                rs.getInt("deneme_sayisi")
            ),
            tokenHash,
            kullaniciId
        );

        if (kodlar.isEmpty()) {
            return basarisiz();
        }

        KodBilgisi kayit = kodlar.getFirst();

        if (!passwordEncoder.matches(
                request.kod(), kayit.hash())) {

            int yeniDeneme = kayit.denemeSayisi() + 1;

            jdbcTemplate.update(
                """
                UPDATE admin_giris_dogrulama
                SET deneme_sayisi = ?,
                    iptal_edildi = ?
                WHERE id = ?
                """,
                yeniDeneme,
                yeniDeneme >= 3,
                kayit.id()
            );

            return basarisiz();
        }

        jdbcTemplate.update(
            """
            UPDATE admin_giris_dogrulama
            SET kullanildi = TRUE
            WHERE id = ?
            """,
            kayit.id()
        );

        jdbcTemplate.update(
            """
            UPDATE giris_guvenligi
            SET hatali_giris_sayisi = 0,
                kilit_bitis_tarihi = NULL,
                son_basarili_giris = NOW()
            WHERE kullanici_id = ?
            """,
            kullaniciId
        );

        String token = oturumService.oturumOlustur(
            kullaniciId, false
        );

        return new AdminOtpResponse(
            true,
            admin.id(),
            admin.kullaniciAdi(),
            admin.rol(),
            "Yonetici girisi basarili.",
            token
        );
    }
}