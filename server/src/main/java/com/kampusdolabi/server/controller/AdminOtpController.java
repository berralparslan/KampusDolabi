package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.request.AdminOtpRequest;
import com.kampusdolabi.server.dto.response.AdminOtpResponse;
import com.kampusdolabi.server.service.AdminOtpService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AdminOtpController {

    private final AdminOtpService service;

    public AdminOtpController(
            AdminOtpService service) {

        this.service = service;
    }

    @PostMapping("/admin-otp-dogrula")
    public ResponseEntity<AdminOtpResponse> dogrula(
            @Valid @RequestBody AdminOtpRequest request) {

        AdminOtpResponse cevap =
                service.dogrula(request);

        if (!cevap.basarili()) {
            return ResponseEntity.status(401)
                    .body(cevap);
        }

        return ResponseEntity.ok(cevap);
    }
}