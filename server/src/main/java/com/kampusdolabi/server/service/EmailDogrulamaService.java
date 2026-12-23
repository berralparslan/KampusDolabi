package com.kampusdolabi.server.service;

import com.kampusdolabi.server.util.OtpUtil;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;

import java.util.Locale;

@Service
public class EmailDogrulamaService {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;

    public EmailDogrulamaService(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            MailService mailService) {

        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
    }

    private record KullaniciBilgisi(
            int id,
            String email,
            boolean dogrulandi,
            String durum) {
    }

    private record KodBilgisi(
            int id,
            String hash,
            int denemeSayisi) {
    }

    private KullaniciBilgisi kullaniciBul(String email) {

        var liste = jdbcTemplate.query(
                """
                        SELECT id, email, email_dogrulandi, hesap_durumu
                        FROM kullanicilar
                        WHERE email = ?
                        FOR UPDATE
                        """,
                (rs, rowNum) -> new KullaniciBilgisi(
                        rs.getInt("id"),
                        rs.getString("email"),
                        rs.getBoolean("email_dogrulandi"),
                        rs.getString("hesap_durumu")),
                email.trim().toLowerCase(Locale.ROOT));

        return liste.isEmpty() ? null : liste.getFirst();
    }

    @Transactional
    public void kodGonder(String email) {

        KullaniciBilgisi kullanici = kullaniciBul(email);

        if (kullanici == null
                || kullanici.dogrulandi()
                || !"AKTIF".equals(kullanici.durum())) {
            return;
        }

        Integer sonDakika = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM email_dogrulama
                        WHERE kullanici_id = ?
                        AND olusturma_tarihi >
                            DATE_SUB(NOW(), INTERVAL 60 SECOND)
                        """,
                Integer.class,
                kullanici.id());

        Integer sonSaat = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM email_dogrulama
                        WHERE kullanici_id = ?
                        AND olusturma_tarihi >
                            DATE_SUB(NOW(), INTERVAL 1 HOUR)
                        """,
                Integer.class,
                kullanici.id());

        if (sonDakika > 0 || sonSaat >= 5) {
            return;
        }

        jdbcTemplate.update(
                """
                        UPDATE email_dogrulama
                        SET iptal_edildi = TRUE
                        WHERE kullanici_id = ?
                        AND kullanildi = FALSE
                        AND iptal_edildi = FALSE
                        """,
                kullanici.id());

        String kod = OtpUtil.kodUret();
        String hash = passwordEncoder.encode(kod);

        jdbcTemplate.update(
                """
                        INSERT INTO email_dogrulama
                        (kullanici_id, email, kod_hash,
                         son_gecerlilik_tarihi)
                        VALUES (?, ?, ?,
                                DATE_ADD(NOW(), INTERVAL 5 MINUTE))
                        """,
                kullanici.id(),
                kullanici.email(),
                hash);

        try {
            mailService.dogrulamaKoduGonder(
                    kullanici.email(), kod);
        } catch (MailException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "E-posta gonderilemedi.");
        }
    }

    @Transactional
    public boolean kodDogrula(String email, String kod) {

        KullaniciBilgisi kullanici = kullaniciBul(email);

        if (kullanici == null
                || kullanici.dogrulandi()
                || !"AKTIF".equals(kullanici.durum())) {
            return false;
        }

        var kodlar = jdbcTemplate.query(
                """
                        SELECT id, kod_hash, deneme_sayisi
                        FROM email_dogrulama
                        WHERE kullanici_id = ?
                        AND email = ?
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
                        rs.getInt("deneme_sayisi")),
                kullanici.id(),
                kullanici.email());

        if (kodlar.isEmpty()) {
            return false;
        }

        KodBilgisi kayit = kodlar.getFirst();

        if (!passwordEncoder.matches(kod, kayit.hash())) {

            int yeniDeneme = kayit.denemeSayisi() + 1;

            jdbcTemplate.update(
                    """
                            UPDATE email_dogrulama
                            SET deneme_sayisi = ?,
                                iptal_edildi = ?
                            WHERE id = ?
                            """,
                    yeniDeneme,
                    yeniDeneme >= 3,
                    kayit.id());

            return false;
        }

        jdbcTemplate.update(
                """
                        UPDATE email_dogrulama
                        SET kullanildi = TRUE
                        WHERE id = ?
                        """,
                kayit.id());

        jdbcTemplate.update(
                """
                        UPDATE kullanicilar
                        SET email_dogrulandi = TRUE
                        WHERE id = ?
                        """,
                kullanici.id());

        int eklenen = jdbcTemplate.update(
                """
                        INSERT INTO kullanici_rozetleri
                        (kullanici_id, rozet_id)
                        SELECT ?, id
                        FROM rozetler
                        WHERE rozet_kodu = 'DOGRULANMIS_OGRENCI'
                        """,
                kullanici.id());

        if (eklenen != 1) {
            throw new IllegalStateException(
                    "Ogrenci rozeti bulunamadi.");
        }

        jdbcTemplate.update(
                """
                        INSERT INTO rozet_gecmisi
                        (kullanici_id, rozet_id,
                         islem_turu, aciklama)
                        SELECT ?, id, 'KAZANILDI',
                               'Ogrenci e-postasi dogrulandi.'
                        FROM rozetler
                        WHERE rozet_kodu = 'DOGRULANMIS_OGRENCI'
                        """,
                kullanici.id());

        return true;
    }
}