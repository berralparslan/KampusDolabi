package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.OturumService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class OturumController {

    private final OturumService oturumService;

    public OturumController(
            OturumService oturumService) {

        this.oturumService = oturumService;
    }

    @GetMapping("/oturum")
    public OturumResponse oturumBilgisi(
            @AuthenticationPrincipal
            OturumResponse oturum) {

        return oturum;
    }

    @PostMapping("/cikis")
    public ResponseEntity<Void> cikis(
            @AuthenticationPrincipal
            OturumResponse oturum) {

        oturumService.oturumKapat(
            oturum.oturumId(),
            oturum.kullaniciId()
        );

        return ResponseEntity.noContent().build();
    }
}