package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;

public record GirisRequest(
    @NotBlank
    @Size(max = 254)
    String kullaniciBilgisi,

    @NotBlank
    @Size(max = 72)
    String sifre,

    boolean beniHatirla
) {}