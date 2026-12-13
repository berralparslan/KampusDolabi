package com.kampusdolabi.server;

import com.kampusdolabi.server.service.ProfilFotografStorageService;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class ProfilFotografStorageTests {

    private final ProfilFotografStorageService storage =
        new ProfilFotografStorageService();

    private byte[] resimUret(
            int genislik, int yukseklik,
            String format) throws Exception {

        BufferedImage resim = new BufferedImage(
            genislik,
            yukseklik,
            BufferedImage.TYPE_INT_RGB
        );

        try (var akis = new ByteArrayOutputStream()) {
            ImageIO.write(resim, format, akis);
            return akis.toByteArray();
        }
    }

    @Test
    void gecerliPngKaydetOkuSil() throws Exception {

        var dosya = new MockMultipartFile(
            "dosya", "test.png", "image/png",
            resimUret(100, 100, "png")
        );

        String ad = storage.kaydet(dosya);

        try {
            assertTrue(ad.endsWith(".png"));
            assertTrue(storage.oku(ad).length > 0);
        } finally {
            storage.sil(ad);
        }

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> storage.oku(ad)
        );

        assertEquals(404, hata.getStatusCode().value());
    }

    @Test
    void jpegPngOlarakKaydedilir() throws Exception {

        var dosya = new MockMultipartFile(
            "dosya", "test.jpg", "image/jpeg",
            resimUret(100, 100, "jpg")
        );

        String ad = storage.kaydet(dosya);

        try {
            assertTrue(ad.endsWith(".png"));

            byte[] veri = storage.oku(ad);

            assertEquals(137, veri[0] & 0xFF);
            assertEquals(80, veri[1] & 0xFF);
            assertEquals(78, veri[2] & 0xFF);
            assertEquals(71, veri[3] & 0xFF);

        } finally {
            storage.sil(ad);
        }
    }

    @Test
    void sahteFotografReddedilir() {

        var dosya = new MockMultipartFile(
            "dosya", "sahte.png", "image/png",
            "Fotograf degil".getBytes()
        );

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> storage.kaydet(dosya)
        );

        assertEquals(400, hata.getStatusCode().value());
    }

    @Test
    void bosDosyaReddedilir() {

        var dosya = new MockMultipartFile(
            "dosya", "bos.png", "image/png",
            new byte[0]
        );

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> storage.kaydet(dosya)
        );

        assertEquals(400, hata.getStatusCode().value());
    }

    @Test
    void buyukDosyaReddedilir() {

        var dosya = new MockMultipartFile(
            "dosya", "buyuk.png", "image/png",
            new byte[5 * 1024 * 1024 + 1]
        );

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> storage.kaydet(dosya)
        );

        assertEquals(413, hata.getStatusCode().value());
    }

    @Test
    void asiriCozunurlukReddedilir() throws Exception {

        var dosya = new MockMultipartFile(
            "dosya", "genis.png", "image/png",
            resimUret(4097, 100, "png")
        );

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> storage.kaydet(dosya)
        );

        assertEquals(400, hata.getStatusCode().value());
    }

    @Test
    void dizinDisinaErisimEngellenir() {

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> storage.oku("../../application.properties")
        );

        assertEquals(404, hata.getStatusCode().value());
    }

    @Test
    void dosyaIsimleriBenzersizdir() throws Exception {

        var dosya = new MockMultipartFile(
            "dosya", "ayni.png", "image/png",
            resimUret(100, 100, "png")
        );

        String birinci = storage.kaydet(dosya);

        try {
            String ikinci = storage.kaydet(dosya);

            try {
                assertNotEquals(birinci, ikinci);
            } finally {
                storage.sil(ikinci);
            }

        } finally {
            storage.sil(birinci);
        }
    }
}