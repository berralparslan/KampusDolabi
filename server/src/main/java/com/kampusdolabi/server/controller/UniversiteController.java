package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.response.AkademikBirimResponse;
import com.kampusdolabi.server.service.UniversiteService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class UniversiteController {

    private final UniversiteService service;

    public UniversiteController(
            UniversiteService service) {
        this.service = service;
    }

    @GetMapping("/universiteler")
    public List<AkademikBirimResponse> universiteler() {
        return service.universiteleriGetir();
    }

    @GetMapping("/universiteler/{id}/fakulteler")
    public List<AkademikBirimResponse> fakulteler(
            @PathVariable Integer id) {
        return service.fakulteleriGetir(id);
    }

    @GetMapping("/fakulteler/{id}/bolumler")
    public List<AkademikBirimResponse> bolumler(
            @PathVariable Integer id) {
        return service.bolumleriGetir(id);
    }

    @GetMapping("/universiteler/{id}/kampusler")
    public List<AkademikBirimResponse> kampusler(
            @PathVariable Integer id) {
        return service.kampusleriGetir(id);
    }
}