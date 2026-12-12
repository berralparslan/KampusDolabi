package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.request.KayitRequest;
import com.kampusdolabi.server.dto.response.KayitResponse;
import com.kampusdolabi.server.service.KayitService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final KayitService kayitService;

    public AuthController(KayitService kayitService) {
        this.kayitService = kayitService;
    }

    @PostMapping("/kayit")
    @ResponseStatus(HttpStatus.CREATED)
    public KayitResponse kayitOl(
            @Valid @RequestBody KayitRequest request) {

        return kayitService.kayitOl(request);
    }
}
