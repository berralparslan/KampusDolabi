package com.kampusdolabi.server.service;

import com.kampusdolabi.server.dto.request.KayitRequest;
import com.kampusdolabi.server.dto.response.KayitResponse;
import com.kampusdolabi.server.entity.*;
import com.kampusdolabi.server.repository.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Locale;
import java.nio.charset.StandardCharsets;

@Service
public class KayitService {

    private final KullaniciRepository kullaniciRepository;
    private final RolRepository rolRepository;
    private final BolumRepository bolumRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    @Value("${app.student-email-domain:}")
    private String ogrenciEmailDomain;

    @Value("${app.university-id:0}")
    private Integer universiteId;

    public KayitService(
            KullaniciRepository kullaniciRepository,
            RolRepository rolRepository,
            BolumRepository bolumRepository,
            PasswordEncoder passwordEncoder,
            JdbcTemplate jdbcTemplate) {

        this.kullaniciRepository = kullaniciRepository;
        this.rolRepository = rolRepository;
        this.bolumRepository = bolumRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public KayitResponse kayitOl(KayitRequest request) {

        String email = request.email()
                .trim().toLowerCase(Locale.ROOT);

        String kullaniciAdi = request.kullaniciAdi()
                .trim().toLowerCase(Locale.ROOT);

        String sifre = request.sifre();

        if (ogrenciEmailDomain.isBlank()
                || universiteId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Universite kayit ayarlari tamamlanmadi.");
        }

        if (!email.endsWith(
                "@" + ogrenciEmailDomain.toLowerCase(Locale.ROOT))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Gecerli ogrenci e-postasi kullanilmalidir.");
        }

        if (!sifre.equals(request.sifreTekrar())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sifreler eslesmiyor.");
        }

        if (!sifre.matches(
                "(?s)^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9]).{8,}$")
                || sifre.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sifre en az 8 karakter, buyuk harf, kucuk harf ve rakam icermelidir.");
        }

        if (kullaniciRepository.existsByEmail(email)
                || kullaniciRepository.existsByKullaniciAdi(kullaniciAdi)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Bu bilgilerle kayit olusturulamadi.");
        }

        Bolum bolum = bolumRepository
                .findById(request.bolumId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Bolum bulunamadi."));

        if (!bolum.getFakulte().getId()
                .equals(request.fakulteId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Fakulte ve bolum uyumsuz.");
        }

        if (!bolum.getFakulte().getUniversite().getId()
                .equals(universiteId)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Bu universite icin kayit yapilamaz.");
        }

        Rol rol = rolRepository.findByRolAdi("STUDENT")
                .orElseThrow(() -> new IllegalStateException(
                        "STUDENT rolu bulunamadi."));

        Kullanici kullanici = new Kullanici();

        kullanici.setAd(request.ad().trim());
        kullanici.setSoyad(request.soyad().trim());
        kullanici.setKullaniciAdi(kullaniciAdi);
        kullanici.setEmail(email);
        kullanici.setSifreHash(passwordEncoder.encode(sifre));
        kullanici.setRol(rol);
        kullanici.setBolum(bolum);
        kullanici.setEmailDogrulandi(false);

        try {
            kullaniciRepository.saveAndFlush(kullanici);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Kullanici kaydi olusturulamadi.");
        }

        Integer id = kullanici.getId();

        jdbcTemplate.update(
                "INSERT INTO profiller (kullanici_id) VALUES (?)",
                id);

        jdbcTemplate.update(
                "INSERT INTO giris_guvenligi (kullanici_id) VALUES (?)",
                id);

        jdbcTemplate.update(
                """
                INSERT INTO sanal_cuzdanlar
                (kullanici_id, bakiye)
                VALUES (?, 2000.00)
                """, id);

        jdbcTemplate.update(
                """
                INSERT INTO bakiye_hareketleri
                (kullanici_id, islem_turu, tutar,
                 onceki_bakiye, sonraki_bakiye,
                 aciklama, islem_anahtari)
                VALUES (?, 'BASLANGIC_BAKIYESI',
                        2000.00, 0.00, 2000.00, ?, ?)
                """,
                id,
                "Yeni kullanici baslangic bakiyesi",
                "BASLANGIC_" + id);

        jdbcTemplate.update(
                """
                INSERT INTO kullanici_guven_puanlari
                (kullanici_id, guven_puani)
                VALUES (?, 70)
                """, id);

        jdbcTemplate.update(
                """
                INSERT INTO guven_puani_gecmisi
                (kullanici_id, islem_turu,
                 onceki_puan, sonraki_puan,
                 puan_degisimi, kaynak_turu,
                 aciklama, islem_anahtari)
                VALUES (?, 'BASLANGIC_PUANI',
                        0, 70, 70, 'SISTEM', ?, ?)
                """,
                id,
                "Yeni kullanici baslangic puani",
                "GUVEN_BASLANGIC_" + id);

        return new KayitResponse(
                id,
                kullaniciAdi,
                false,
                "Kayit basarili. E-posta dogrulamasi gereklidir."
        );
    }
}
