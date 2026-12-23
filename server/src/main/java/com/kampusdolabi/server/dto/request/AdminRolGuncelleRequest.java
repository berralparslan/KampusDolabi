package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;

public record AdminRolGuncelleRequest(

    @NotBlank
    @Pattern(regexp = "^(STUDENT|ADMIN|SUPER_ADMIN)$")
    String yeniRol,

    @NotBlank
    @Size(max = 1000)
    String gerekce

) {}