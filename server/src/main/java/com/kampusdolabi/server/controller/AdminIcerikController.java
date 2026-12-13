package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.request.IcerikModerasyonRequest;
import com.kampusdolabi.server.dto.response.*;
import com.kampusdolabi.server.enums.IcerikTuru;
import com.kampusdolabi.server.service.AdminIcerikService;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/icerikler")
@PreAuthorize(
    "hasAnyRole('ADMIN','SUPER_ADMIN') and " +
    "hasAuthority('ADMIN_PERMISSION_ICERIK_YONET')"
)
public class AdminIcerikController {

    private final AdminIcerikService service;

    public AdminIcerikController(
            AdminIcerikService service) {
        this.service = service;
    }

    @GetMapping("/{tur}")
    public List<AdminIcerikResponse> listele(
            @AuthenticationPrincipal OturumResponse oturum,
            @PathVariable IcerikTuru tur,
            @RequestParam(required = false)
            String arama,
            @RequestParam(required = false)
            Boolean gizli,
            @RequestParam(required = false)
            Integer kullaniciId,
            @RequestParam(defaultValue = "0")
            int sayfa,
            @RequestParam(defaultValue = "20")
            int boyut) {

        return service.listele(
            oturum.kullaniciId(),
            oturum.rol(),
            tur,
            arama,
            gizli,
            kullaniciId,
            sayfa,
            boyut
        );
    }

    @GetMapping("/{tur}/{id}")
    public AdminIcerikDetayResponse detay(
            @AuthenticationPrincipal OturumResponse oturum,
            @PathVariable IcerikTuru tur,
            @PathVariable int id) {

        return service.detay(
            oturum.kullaniciId(),
            oturum.rol(),
            tur,
            id
        );
    }

    @PostMapping("/{tur}/{id}/moderasyon")
    public AdminIcerikResponse moderasyon(
            @AuthenticationPrincipal OturumResponse oturum,
            @PathVariable IcerikTuru tur,
            @PathVariable int id,
            @Valid @RequestBody
            IcerikModerasyonRequest request) {

        return service.moderasyon(
            oturum.kullaniciId(),
            oturum.rol(),
            tur,
            id,
            request
        );
    }
}