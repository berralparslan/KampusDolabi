package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.request.ProfilGuncelleRequest;
import com.kampusdolabi.server.dto.response.ProfilResponse;
import com.kampusdolabi.server.dto.response.KendiProfilResponse;
import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.ProfilService;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ProfilController {

    private final ProfilService profilService;

    public ProfilController(ProfilService profilService) {
        this.profilService = profilService;
    }

    @GetMapping("/profiller/{id}")
    public ProfilResponse profilGetir(
            @PathVariable Integer id,
            @AuthenticationPrincipal OturumResponse oturum) {

        return profilService.profilGetir(oturum.kullaniciId(), id);
    }

    @GetMapping("/profilim")
    public KendiProfilResponse kendiProfilim(
            @AuthenticationPrincipal OturumResponse oturum) {

        return profilService.kendiProfiliniGetir(
            oturum.kullaniciId()
        );
    }

    @PutMapping("/profilim")
    public KendiProfilResponse profilGuncelle(
            @AuthenticationPrincipal OturumResponse oturum,
            @Valid @RequestBody ProfilGuncelleRequest request) {

        return profilService.profilGuncelle(
            oturum.kullaniciId(),
            request
        );
    }
}