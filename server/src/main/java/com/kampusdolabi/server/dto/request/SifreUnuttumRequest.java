package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;

public record SifreUnuttumRequest(
    @NotBlank
    @Email
    @Size(max = 254)
    String email
) {}