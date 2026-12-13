package com.kampusdolabi.server.service;

import com.kampusdolabi.server.dto.request.SifreSifirlamaRequest;
import com.kampusdolabi.server.util.OtpUtil;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class SifreSifirlamaService {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final OturumService oturumService;

    public SifreSifirlamaService(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            MailService mailService,
            OturumService oturumService) {

        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
        this.oturumService = oturumService;
    }

    private record KullaniciBilgisi(
        int id,
        String email,
        String sifreHash
    ) {}

    private record KodBilgisi(
        int id,
        String hash,
        int denemeSayisi
    ) {}

    private KullaniciBilgisi kullaniciBul(String email) {

        var liste = jdbcTemplate.query(
            """
            SELECT k.id, k.email, k.sifre_hash
            FROM kullanicilar k
            JOIN roller r ON r.id = k.rol_id
            WHERE k.email = ?
            AND k.email_dogrulandi = TRUE
            AND k.hesap_durumu IN ('AKTIF', 'KISITLI')
            AND r.rol_adi = 'STUDENT'
            FOR UPDATE
            """,
            (rs, rowNum) -> new KullaniciBilgisi(
                rs.getInt("id"),
                rs.getString("email"),
                rs.getString("sifre_hash")
            ),
            email.trim().toLowerCase(Locale.ROOT)
        );

        return liste.isEmpty() ? null : liste.getFirst();
    }

    @Transactional
    public void kodGonder(String email) {

        KullaniciBilgisi kullanici = kullaniciBul(email);

        if (kullanici == null) {
            return;
        }

        Integer sonDakika = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM sifre_sifirlama
            WHERE kullanici_id = ?
            AND olusturma_tarihi >
                DATE_SUB(NOW(), INTERVAL 60 SECOND)
            """,
            Integer.class,
            kullanici.id()
        );

        Integer sonSaat = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM sifre_sifirlama
            WHERE kullanici_id = ?
            AND olusturma_tarihi >
                DATE_SUB(NOW(), INTERVAL 1 HOUR)
            """,
            Integer.class,
            kullanici.id()
        );

        if (sonDakika > 0 || sonSaat >= 5) {
            return;
        }

        jdbcTemplate.update(
            """
            UPDATE sifre_sifirlama
            SET iptal_edildi = TRUE
            WHERE kullanici_id = ?
            AND kullanildi = FALSE
            AND iptal_edildi = FALSE
            """,
            kullanici.id()
        );

        String kod = OtpUtil.kodUret();
        String hash = passwordEncoder.encode(kod);

        jdbcTemplate.update(
            """
            INSERT INTO sifre_sifirlama
            (
                kullanici_id,
                kod_hash,
                son_gecerlilik_tarihi
            )
            VALUES (
                ?, ?,
                DATE_ADD(NOW(), INTERVAL 5 MINUTE)
            )
            """,
            kullanici.id(),
            hash
        );

        mailService.sifreSifirlamaKoduGonder(
            kullanici.email(),
            kod
        );
    }

    @Transactional
    public boolean sifreSifirla(
            SifreSifirlamaRequest request) {

        String yeniSifre = request.yeniSifre();

        if (!yeniSifre.equals(
                request.yeniSifreTekrar())) {
            return false;
        }

        if (!yeniSifre.matches(
                "(?s)^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9]).{8,}$")) {
            return false;
        }

        if (yeniSifre.getBytes(
                StandardCharsets.UTF_8).length > 72) {
            return false;
        }

        KullaniciBilgisi kullanici =
                kullaniciBul(request.email());

        if (kullanici == null) {
            return false;
        }

        var kodlar = jdbcTemplate.query(
            """
            SELECT id, kod_hash, deneme_sayisi
            FROM sifre_sifirlama
            WHERE kullanici_id = ?
            AND kullanildi = FALSE
            AND iptal_edildi = FALSE
            AND deneme_sayisi < 3
            AND son_gecerlilik_tarihi > NOW()
            ORDER BY id DESC
            LIMIT 1
            FOR UPDATE
            """,
            (rs, rowNum) -> new KodBilgisi(
                rs.getInt("id"),
                rs.getString("kod_hash"),
                rs.getInt("deneme_sayisi")
            ),
            kullanici.id()
        );

        if (kodlar.isEmpty()) {
            return false;
        }

        KodBilgisi kayit = kodlar.getFirst();

        if (!passwordEncoder.matches(
                request.kod(), kayit.hash())) {

            int yeniDeneme = kayit.denemeSayisi() + 1;

            jdbcTemplate.update(
                """
                UPDATE sifre_sifirlama
                SET deneme_sayisi = ?,
                    iptal_edildi = ?
                WHERE id = ?
                """,
                yeniDeneme,
                yeniDeneme >= 3,
                kayit.id()
            );

            return false;
        }

        if (passwordEncoder.matches(
                yeniSifre, kullanici.sifreHash())) {
            return false;
        }

        String yeniHash = passwordEncoder.encode(yeniSifre);

        jdbcTemplate.update(
            """
            UPDATE kullanicilar
            SET sifre_hash = ?
            WHERE id = ?
            """,
            yeniHash,
            kullanici.id()
        );

        jdbcTemplate.update(
            """
            UPDATE giris_guvenligi
            SET hatali_giris_sayisi = 0,
                kilit_bitis_tarihi = NULL
            WHERE kullanici_id = ?
            """,
            kullanici.id()
        );

        jdbcTemplate.update(
            """
            UPDATE sifre_sifirlama
            SET kullanildi = TRUE
            WHERE id = ?
            """,
            kayit.id()
        );

        jdbcTemplate.update(
            """
            UPDATE sifre_sifirlama
            SET iptal_edildi = TRUE
            WHERE kullanici_id = ?
            AND kullanildi = FALSE
            AND iptal_edildi = FALSE
            """,
            kullanici.id()
        );

        oturumService.tumOturumlariKapat(
            kullanici.id()
        );

        return true;
    }
}