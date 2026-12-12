package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.request.*;
import com.kampusdolabi.server.dto.response.*;
import com.kampusdolabi.server.service.EmailDogrulamaService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class EmailDogrulamaController {

    private final EmailDogrulamaService service;

    public EmailDogrulamaController(
            EmailDogrulamaService service) {
        this.service = service;
    }

    @PostMapping("/kod-gonder")
    public EmailDogrulamaResponse kodGonder(
            @Valid @RequestBody
            KodTekrarGonderRequest request) {

        service.kodGonder(request.email());

        return new EmailDogrulamaResponse(
            true,
            "Hesap uygunsa dogrulama kodu gonderilecektir."
        );
    }

    @PostMapping("/email-dogrula")
    public ResponseEntity<EmailDogrulamaResponse> dogrula(
            @Valid @RequestBody
            EmailDogrulamaRequest request) {

        boolean sonuc = service.kodDogrula(
            request.email(), request.kod());

        if (!sonuc) {
            return ResponseEntity.badRequest().body(
                new EmailDogrulamaResponse(
                    false,
                    "Kod gecersiz veya suresi dolmus."
                )
            );
        }

        return ResponseEntity.ok(
            new EmailDogrulamaResponse(
                true,
                "E-posta basariyla dogrulandi."
            )
        );
    }
}