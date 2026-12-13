package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.request.GirisRequest;
import com.kampusdolabi.server.dto.response.GirisResponse;
import com.kampusdolabi.server.service.GirisService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class GirisController {

    private final GirisService girisService;

    public GirisController(GirisService girisService) {
        this.girisService = girisService;
    }

    @PostMapping("/giris")
    public ResponseEntity<GirisResponse> giris(
            @Valid @RequestBody GirisRequest request) {

        GirisResponse sonuc = girisService.girisYap(request);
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