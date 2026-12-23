package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.request.*;
import com.kampusdolabi.server.dto.response.*;
import com.kampusdolabi.server.service.SifreSifirlamaService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class SifreSifirlamaController {

    private final SifreSifirlamaService service;

    public SifreSifirlamaController(
            SifreSifirlamaService service) {

        this.service = service;
    }

    @PostMapping("/sifremi-unuttum")
    public SifreSifirlamaResponse sifremiUnuttum(
            @Valid @RequestBody
            SifreUnuttumRequest request) {

        try {
            service.kodGonder(request.email());
        } catch (MailException e) {
            System.err.println(
                "Sifre sifirlama e-postasi gonderilemedi."
            );
        }

        return new SifreSifirlamaResponse(
            true,
            "Hesap uygunsa sifre sifirlama kodu gonderilecektir."
        );
    }

    @PostMapping("/sifre-sifirla")
    public ResponseEntity<SifreSifirlamaResponse> sifreSifirla(
            @Valid @RequestBody
            SifreSifirlamaRequest request) {

        boolean sonuc = service.sifreSifirla(request);

        if (!sonuc) {
            return ResponseEntity.badRequest().body(
                new SifreSifirlamaResponse(
                    false,
                    "Kod veya yeni sifre gecersiz."
                )
            );
        }

        return ResponseEntity.ok(
            new SifreSifirlamaResponse(
                true,
                "Sifreniz basariyla degistirildi."
            )
        );
    }
}