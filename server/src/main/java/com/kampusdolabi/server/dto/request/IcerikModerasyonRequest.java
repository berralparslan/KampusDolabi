package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;

public record IcerikModerasyonRequest(

    @NotNull
    Boolean gizle,

    @NotBlank
    @Size(max = 1000)
    String gerekce

) {}