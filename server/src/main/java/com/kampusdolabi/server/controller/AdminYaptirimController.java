package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.request.*;
import com.kampusdolabi.server.dto.response.*;
import com.kampusdolabi.server.service.AdminYaptirimService;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/kullanicilar/{id}/yaptirimlar")
public class AdminYaptirimController {

    private final AdminYaptirimService service;

    public AdminYaptirimController(
            AdminYaptirimService service) {

        this.service = service;
    }

    @GetMapping
    @PreAuthorize(
        "hasAnyRole('ADMIN','SUPER_ADMIN') and " +
        "hasAuthority('ADMIN_PERMISSION_KULLANICI_GORUNTULE')"
    )
    public List<YaptirimResponse> listele(
            @PathVariable int id) {

        return service.yaptirimlariGetir(id);
    }

    @PostMapping
    @PreAuthorize(
        "hasAnyRole('ADMIN','SUPER_ADMIN') and " +
        "hasAuthority('ADMIN_PERMISSION_KULLANICI_KISITLA')"
    )
    public List<YaptirimResponse> uygula(
            @AuthenticationPrincipal OturumResponse oturum,
            @PathVariable int id,
            @Valid @RequestBody
            KullaniciYaptirimRequest request) {

        return service.yaptirimUygula(
            oturum.kullaniciId(),
            id,
            request
        );
    }

    @PostMapping("/{yaptirimId}/kaldir")
    @PreAuthorize(
        "hasAnyRole('ADMIN','SUPER_ADMIN') and " +
        "hasAuthority('ADMIN_PERMISSION_KULLANICI_KISITLA')"
    )
    public List<YaptirimResponse> kaldir(
            @AuthenticationPrincipal OturumResponse oturum,
            @PathVariable int id,
            @PathVariable long yaptirimId,
            @Valid @RequestBody
            YaptirimKaldirRequest request) {

        return service.yaptirimKaldir(
            oturum.kullaniciId(),
            id,
            yaptirimId,
            request.gerekce()
        );
    }
}