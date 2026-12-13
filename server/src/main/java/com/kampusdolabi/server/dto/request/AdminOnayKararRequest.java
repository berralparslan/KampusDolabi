package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;

public record AdminOnayKararRequest(

    @NotBlank
    @Pattern(regexp = "^(ONAYLANDI|REDDEDILDI)$")
    String karar,

    @NotBlank
    @Size(max = 1000)
    String aciklama

) {}