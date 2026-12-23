package com.kampusdolabi.server;

import com.kampusdolabi.server.service.ProfilService;
import com.kampusdolabi.server.dto.request.ProfilGuncelleRequest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ProfilServiceTests {

    @Autowired
    private ProfilService profilService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Integer testKullaniciId() {
        return jdbcTemplate.queryForObject(
            """
            SELECT id FROM kullanicilar
            WHERE kullanici_adi = 'melike_test01'
            AND email = 'melike.test01@ogrenci.ibu.edu.tr'
            """,
            Integer.class
        );
    }

    @Test
    void profilGoruntulemeTesti() {

        var profil = profilService.profilGetir(
            testKullaniciId()
        );

        assertEquals("melike_test01", profil.kullaniciAdi());
        assertEquals(70, profil.guvenPuani());
        assertNotNull(profil.rozetler());
    }

    @Test
    void kendiProfilTesti() {

        var profil = profilService.kendiProfiliniGetir(
            testKullaniciId()
        );

        assertEquals("Melike", profil.ad());
        assertTrue(profil.emailDogrulandi());
        assertTrue(profil.favorilerGizli());
    }

    @Test
    void profilGuncellemeTesti() {

        var istek = new ProfilGuncelleRequest(
            "Kampus Dolabi test profili",
            165,
            new BigDecimal("55.00"),
            false
        );

        var sonuc = profilService.profilGuncelle(
            testKullaniciId(), istek
        );

        assertEquals(
            "Kampus Dolabi test profili",
            sonuc.profil().biyografi()
        );

        assertEquals(165, sonuc.boyCm());

        assertEquals(
            0,
            new BigDecimal("55.00")
                .compareTo(sonuc.kiloKg())
        );

        assertFalse(sonuc.favorilerGizli());
    }

    @Test
    void olmayanProfilTesti() {

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> profilService.profilGetir(999999)
        );

        assertEquals(404, hata.getStatusCode().value());
    }

    @Test
    void dogrulanmamisProfilTesti() {

        Integer id = testKullaniciId();

        jdbcTemplate.update(
            """
            UPDATE kullanicilar
            SET email_dogrulandi = FALSE
            WHERE id = ?
            """,
            id
        );

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> profilService.profilGetir(id)
        );

        assertEquals(404, hata.getStatusCode().value());
    }

    @Test
    void kisitliProfilGuncellemeTesti() {

        Integer id = testKullaniciId();

        jdbcTemplate.update(
            """
            UPDATE kullanicilar
            SET hesap_durumu = 'KISITLI'
            WHERE id = ?
            """,
            id
        );

        var istek = new ProfilGuncelleRequest(
            "Test", 165,
            new BigDecimal("55.00"), true
        );

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> profilService.profilGuncelle(id, istek)
        );

        assertEquals(403, hata.getStatusCode().value());
    }

    @Test
    void karsilikliEngellemeTesti() {

        Integer id1 = testKullaniciId();

        Integer id2 = jdbcTemplate.queryForObject(
            """
            SELECT id FROM kullanicilar
            WHERE kullanici_adi = 'melike_test02'
            """,
            Integer.class
        );

        jdbcTemplate.update(
            """
            UPDATE kullanicilar
            SET email_dogrulandi = TRUE,
                hesap_durumu = 'AKTIF'
            WHERE id = ?
            """,
            id2
        );

        jdbcTemplate.update(
            """
            INSERT INTO kullanici_engelleri
                (engelleyen_id, engellenen_id)
            VALUES (?, ?)
            """,
            id1, id2
        );

        assertEquals(404, assertThrows(
            ResponseStatusException.class,
            () -> profilService.profilGetir(id1, id2)
        ).getStatusCode().value());

        assertEquals(404, assertThrows(
            ResponseStatusException.class,
            () -> profilService.profilGetir(id2, id1)
        ).getStatusCode().value());

        assertNotNull(
            profilService.kendiProfiliniGetir(id1)
        );

        assertNotNull(
            profilService.kendiProfiliniGetir(id2)
        );
    }

    @Test
    void dogrulanmamisKendiProfilTesti() {

        Integer id = testKullaniciId();

        jdbcTemplate.update(
            """
            UPDATE kullanicilar
            SET email_dogrulandi = FALSE
            WHERE id = ?
            """,
            id
        );

        var profil =
            profilService.kendiProfiliniGetir(id);

        assertNotNull(profil);
        assertFalse(profil.emailDogrulandi());
    }
}