package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.request.*;
import com.kampusdolabi.server.dto.response.*;
import com.kampusdolabi.server.service.AdminOnayService;
import com.kampusdolabi.server.service.AdminOnayKararService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/onay-talepleri")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminOnayController {

    private final AdminOnayService service;
    private final AdminOnayKararService kararService;

    public AdminOnayController(
            AdminOnayService service,
            AdminOnayKararService kararService) {

        this.service = service;
        this.kararService = kararService;
    }

    @PostMapping
    @PreAuthorize(
        "hasAnyAuthority(" +
        "'ADMIN_PERMISSION_KULLANICI_KISITLA'," +
        "'ADMIN_PERMISSION_ADMIN_ROL_YONET')"
    )
    public ResponseEntity<Void> talepOlustur(
            @AuthenticationPrincipal OturumResponse oturum,
            @Valid @RequestBody
            AdminOnayTalepRequest request) {

        service.talepOlustur(
            oturum.kullaniciId(),
            request
        );

        return ResponseEntity.status(201).build();
    }

    @GetMapping
    public List<AdminOnayResponse> listele(
            @AuthenticationPrincipal OturumResponse oturum,
            @RequestParam(defaultValue = "BEKLIYOR")
            String durum,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {

        return service.talepleriGetir(
            oturum.kullaniciId(),
            oturum.rol(),
            durum,
            sayfa,
            boyut
        );
    }

    @PostMapping("/{id}/karar")
    @PreAuthorize(
        "hasRole('SUPER_ADMIN') and " +
        "hasAnyAuthority(" +
        "'ADMIN_PERMISSION_ADMIN_ROL_YONET'," +
        "'ADMIN_PERMISSION_KALICI_KAPATMA_ONAYLA')"
    )
    public ResponseEntity<Void> kararVer(
            @AuthenticationPrincipal OturumResponse oturum,
            @PathVariable long id,
            @Valid @RequestBody
            AdminOnayKararRequest request) {

        kararService.kararVer(
            oturum.kullaniciId(),
            id,
            request
        );

        return ResponseEntity.noContent().build();
    }
}