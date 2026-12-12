package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;

public record SifreSifirlamaRequest(

    @NotBlank
    @Email
    @Size(max = 254)
    String email,

    @NotBlank
    @Pattern(regexp = "^[0-9]{6}$")
    String kod,

    @NotBlank
    @Size(min = 8, max = 72)
    String yeniSifre,

    @NotBlank
    @Size(max = 72)
    String yeniSifreTekrar

) {}