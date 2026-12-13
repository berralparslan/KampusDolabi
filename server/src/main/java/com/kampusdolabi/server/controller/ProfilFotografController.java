package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.ProfilFotografService;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class ProfilFotografController {

    private final ProfilFotografService service;

    public ProfilFotografController(
            ProfilFotografService service) {

        this.service = service;
    }

    @PostMapping(
        value = "/profilim/fotograf",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<Void> fotografYukle(
            @AuthenticationPrincipal OturumResponse oturum,
            @RequestParam("dosya") MultipartFile dosya) {

        service.fotografYukle(
            oturum.kullaniciId(), dosya
        );

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/profiller/{id}/fotograf")
    public ResponseEntity<byte[]> fotografGetir(
            @PathVariable Integer id,
            @AuthenticationPrincipal OturumResponse oturum) {

        byte[] fotograf = service.fotografGetir(
            oturum.kullaniciId(), id
        );

        return ResponseEntity.ok()
            .contentType(MediaType.IMAGE_PNG)
            .cacheControl(CacheControl.noStore())
            .header("X-Content-Type-Options", "nosniff")
            .body(fotograf);
    }

    @DeleteMapping("/profilim/fotograf")
    public ResponseEntity<Void> fotografSil(
            @AuthenticationPrincipal OturumResponse oturum) {

        service.fotografSil(
            oturum.kullaniciId()
        );

        return ResponseEntity.noContent().build();
    }
}