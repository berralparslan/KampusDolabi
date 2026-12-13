package com.kampusdolabi.server;

import com.kampusdolabi.server.service.ProfilFotografService;
import com.kampusdolabi.server.service.ProfilFotografStorageService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ProfilFotografTransactionTests {

    @Autowired
    private ProfilFotografService service;

    @Autowired
    private ProfilFotografStorageService storage;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Integer kullaniciId() {
        return jdbcTemplate.queryForObject(
            """
            SELECT id FROM kullanicilar
            WHERE kullanici_adi = 'melike_test01'
              AND email = 'melike.test01@ogrenci.ibu.edu.tr'
            """,
            Integer.class
        );
    }

    private String fotografAdi(Integer id) {
        return jdbcTemplate.queryForObject(
            """
            SELECT profil_fotografi
            FROM profiller
            WHERE kullanici_id = ?
            """,
            String.class, id
        );
    }

    private MockMultipartFile fotograf() throws Exception {

        var resim = new BufferedImage(
            100, 100,
            BufferedImage.TYPE_INT_RGB
        );

        try (var akis = new ByteArrayOutputStream()) {

            ImageIO.write(resim, "png", akis);

            return new MockMultipartFile(
                "dosya", "test.png",
                "image/png",
                akis.toByteArray()
            );
        }
    }

    @Test
    void rollbackYeniFotografiTemizler() throws Exception {

        Integer id = kullaniciId();
        String eski = fotografAdi(id);

        service.fotografYukle(id, fotograf());

        String yeni = fotografAdi(id);

        assertNotNull(yeni);
        assertNotEquals(eski, yeni);
        assertTrue(storage.oku(yeni).length > 0);

        TestTransaction.flagForRollback();
        TestTransaction.end();

        try {
            assertEquals(eski, fotografAdi(id));

            var hata = assertThrows(
                ResponseStatusException.class,
                () -> storage.oku(yeni)
            );

            assertEquals(404, hata.getStatusCode().value());

            if (eski != null) {
                assertTrue(storage.oku(eski).length > 0);
            }
        } finally {
            storage.sil(yeni);
        }
    }

    @Test
    void kisitliHesapFotografYukleyemez()
            throws Exception {

        Integer id = kullaniciId();

        jdbcTemplate.update(
            """
            UPDATE kullanicilar
            SET hesap_durumu = 'KISITLI'
            WHERE id = ?
            """,
            id
        );

        var dosya = fotograf();

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> service.fotografYukle(id, dosya)
        );

        assertEquals(403, hata.getStatusCode().value());
    }

    @Test
    void kisitliHesapFotografSilemez() {

        Integer id = kullaniciId();

        jdbcTemplate.update(
            """
            UPDATE kullanicilar
            SET hesap_durumu = 'KISITLI'
            WHERE id = ?
            """,
            id
        );

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> service.fotografSil(id)
        );

        assertEquals(403, hata.getStatusCode().value());
    }
}