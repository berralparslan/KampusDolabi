package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;

public record AdminOnayTalepRequest(

    @NotNull
    @Positive
    Integer hedefKullaniciId,

    @NotBlank
    @Pattern(regexp = "^(KALICI_HESAP_KAPATMA|ROL_DEGISIKLIGI)$")
    String talepTuru,

    @Pattern(regexp = "^(STUDENT|ADMIN|SUPER_ADMIN)$")
    String yeniRol,

    @NotBlank
    @Size(max = 1000)
    String gerekce

) {}