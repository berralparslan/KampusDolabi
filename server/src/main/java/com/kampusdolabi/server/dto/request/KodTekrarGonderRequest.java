package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;

public record KodTekrarGonderRequest(

    @NotBlank
    @Email
    @Size(max = 254)
    String email

) {
}