package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;

public record EmailDogrulamaRequest(

    @NotBlank
    @Email
    @Size(max = 254)
    String email,

    @NotBlank
    @Pattern(regexp = "^[0-9]{6}$")
    String kod

) {
}