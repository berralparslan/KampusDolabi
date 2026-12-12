package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.response.AdminYetkiResponse;
import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.AdminYetkiService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminYetkiController {

    private final AdminYetkiService adminYetkiService;

    public AdminYetkiController(
            AdminYetkiService adminYetkiService) {

        this.adminYetkiService = adminYetkiService;
    }

    @GetMapping("/yetkilerim")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public AdminYetkiResponse yetkilerim(
            @AuthenticationPrincipal OturumResponse oturum) {

        return new AdminYetkiResponse(
            oturum.kullaniciId(),
            oturum.rol(),
            adminYetkiService.yetkileriGetir(
                oturum.kullaniciId(),
                oturum.rol()
            ),
            adminYetkiService.yetkiKodlariniGetir(
                oturum.kullaniciId(),
                oturum.rol()
            )
        );
    }
}