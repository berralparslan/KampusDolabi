package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;

public record AdminOtpRequest(

    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9_-]{43}$")
    String dogrulamaToken,

    @NotBlank
    @Pattern(regexp = "^[0-9]{6}$")
    String kod

) {}