package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.request.GirisRequest;
import com.kampusdolabi.server.dto.response.GirisResponse;
import com.kampusdolabi.server.service.GirisService;

import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.mail.MailException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class GirisController {

    private static final Logger logger =
        LoggerFactory.getLogger(GirisController.class);

    private final GirisService girisService;

    public GirisController(GirisService girisService) {
        this.girisService = girisService;
    }

    @PostMapping("/giris")
    public ResponseEntity<GirisResponse> giris(
            @Valid @RequestBody GirisRequest request) {

        GirisResponse sonuc;

        try {
            sonuc = girisService.girisYap(request);
        } catch (MailException e) {

            logger.warn(
                "Yonetici OTP e-postasi gonderilemedi: {}",
                e.getClass().getSimpleName()
            );

            return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new GirisResponse(
                    false,
                    null,
                    null,
                    null,
                    false,
                    null,
                    "Dogrulama hizmeti gecici olarak kullanilamiyor. Daha sonra tekrar deneyiniz."
                ));
        }

        if (sonuc.otpGerekli()) {
            return ResponseEntity.accepted().body(sonuc);
        }

        if (!sonuc.basarili()) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(sonuc);
        }

        return ResponseEntity.ok(sonuc);
    }
}