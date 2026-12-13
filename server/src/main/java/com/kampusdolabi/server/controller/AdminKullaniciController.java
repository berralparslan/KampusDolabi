package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.response.*;
import com.kampusdolabi.server.service.AdminKullaniciService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/kullanicilar")
@PreAuthorize(
    "hasAnyRole('ADMIN','SUPER_ADMIN') and " +
    "hasAuthority('ADMIN_PERMISSION_KULLANICI_GORUNTULE')"
)
public class AdminKullaniciController {

    private final AdminKullaniciService service;

    public AdminKullaniciController(
            AdminKullaniciService service) {
        this.service = service;
    }

    @GetMapping
    public List<AdminKullaniciResponse> listele(
            @RequestParam(required = false) String arama,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String rol,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {

        return service.kullanicilariGetir(
            arama, durum, rol, sayfa, boyut
        );
    }

    @GetMapping("/{id}")
    public AdminKullaniciDetayResponse detay(
            @PathVariable Integer id) {

        return service.kullaniciDetay(id);
    }
}