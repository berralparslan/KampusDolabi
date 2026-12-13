package com.kampusdolabi.server.service;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class ProfilFotografStorageService {

    private static final long MAKSIMUM_BOYUT =
        5 * 1024 * 1024;

    private final Path klasor =
        Path.of("uploads", "profil")
            .toAbsolutePath()
            .normalize();

    public String kaydet(MultipartFile dosya) {

        if (dosya == null || dosya.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Fotograf bos olamaz."
            );
        }

        if (dosya.getSize() > MAKSIMUM_BOYUT) {
            throw new ResponseStatusException(
                HttpStatus.PAYLOAD_TOO_LARGE,
                "Fotograf en fazla 5 MB olabilir."
            );
        }

        try (
            var akis = dosya.getInputStream();
            ImageInputStream girdi =
                ImageIO.createImageInputStream(akis)
        ) {

            if (girdi == null) {
                throw gecersizFotograf();
            }

            var okuyucular = ImageIO.getImageReaders(girdi);

            if (!okuyucular.hasNext()) {
                throw gecersizFotograf();
            }

            ImageReader okuyucu = okuyucular.next();

            BufferedImage fotograf;

            try {
                okuyucu.setInput(girdi, true, true);

                String format = okuyucu.getFormatName();

                if (!format.equalsIgnoreCase("JPEG")
                        && !format.equalsIgnoreCase("PNG")) {
                    throw gecersizFotograf();
                }

                int genislik = okuyucu.getWidth(0);
                int yukseklik = okuyucu.getHeight(0);

                if (genislik <= 0 || yukseklik <= 0
                        || genislik > 4096
                        || yukseklik > 4096
                        || (long) genislik * yukseklik
                            > 16000000L) {

                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Fotograf cozunurlugu cok yuksek."
                    );
                }

                fotograf = okuyucu.read(0);

            } finally {
                okuyucu.dispose();
            }

            if (fotograf == null) {
                throw gecersizFotograf();
            }

            Files.createDirectories(klasor);

            String dosyaAdi =
                UUID.randomUUID() + ".png";

            Path hedef = guvenliYol(dosyaAdi);

            try {
                if (!ImageIO.write(
                        fotograf, "png", hedef.toFile())) {
                    throw new IOException(
                        "Fotograf kaydedilemedi."
                    );
                }

                if (Files.size(hedef) > MAKSIMUM_BOYUT) {
                    throw new ResponseStatusException(
                        HttpStatus.PAYLOAD_TOO_LARGE,
                        "Islenen fotograf 5 MB sinirini asiyor."
                    );
                }

            } catch (IOException | RuntimeException e) {
                Files.deleteIfExists(hedef);
                throw e;
            }

            return dosyaAdi;

        } catch (IOException e) {
            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Fotograf islenemedi."
            );
        }
    }

    private ResponseStatusException gecersizFotograf() {

        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Yalnizca gecerli JPEG ve PNG kabul edilir."
        );
    }

    private Path guvenliYol(String dosyaAdi) {

        if (dosyaAdi == null
                || !dosyaAdi.matches(
                    "[a-f0-9-]{36}\\.png")) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Fotograf bulunamadi."
            );
        }

        return klasor.resolve(dosyaAdi).normalize();
    }

    public byte[] oku(String dosyaAdi) {

        Path yol = guvenliYol(dosyaAdi);

        if (!Files.isRegularFile(yol)
                || Files.isSymbolicLink(yol)) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Fotograf bulunamadi."
            );
        }

        try {
            return Files.readAllBytes(yol);

        } catch (IOException e) {
            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Fotograf okunamadi."
            );
        }
    }

    public void sil(String dosyaAdi) {

        if (dosyaAdi == null || dosyaAdi.isBlank()) {
            return;
        }

        try {
            Files.deleteIfExists(guvenliYol(dosyaAdi));

        } catch (IOException e) {
            throw new IllegalStateException(
                "Fotograf silinemedi.", e
            );
        }
    }
}