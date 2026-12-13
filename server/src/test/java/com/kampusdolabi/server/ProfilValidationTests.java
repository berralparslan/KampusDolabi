package com.kampusdolabi.server;

import com.kampusdolabi.server.dto.request.ProfilGuncelleRequest;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ProfilValidationTests {

    private boolean gecerli(ProfilGuncelleRequest istek) {

        try (ValidatorFactory factory =
                Validation.buildDefaultValidatorFactory()) {

            return factory.getValidator()
                    .validate(istek)
                    .isEmpty();
        }
    }

    @Test
    void gecerliProfil() {
        assertTrue(gecerli(new ProfilGuncelleRequest(
            "Test profil", 165,
            new BigDecimal("55.00"), true
        )));
    }

    @Test
    void uzunBiyografi() {
        assertFalse(gecerli(new ProfilGuncelleRequest(
            "A".repeat(201), 165,
            new BigDecimal("55.00"), true
        )));
    }

    @Test
    void gecersizBoy() {
        assertFalse(gecerli(new ProfilGuncelleRequest(
            "Test", 300,
            new BigDecimal("55.00"), true
        )));
    }

    @Test
    void gecersizKilo() {
        assertFalse(gecerli(new ProfilGuncelleRequest(
            "Test", 165,
            new BigDecimal("-10.00"), true
        )));
    }

    @Test
    void fazlaOndalikBasamak() {
        assertFalse(gecerli(new ProfilGuncelleRequest(
            "Test", 165,
            new BigDecimal("55.123"), true
        )));
    }

    @Test
    void eksikGizlilikAyari() {
        assertFalse(gecerli(new ProfilGuncelleRequest(
            "Test", 165,
            new BigDecimal("55.00"), null
        )));
    }

    @Test
    void istegeBagliAlanlarBos() {
        assertTrue(gecerli(new ProfilGuncelleRequest(
            null, null, null, true
        )));
    }
}