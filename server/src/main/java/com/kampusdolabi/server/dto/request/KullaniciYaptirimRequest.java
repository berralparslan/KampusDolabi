package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;

public record KullaniciYaptirimRequest(

    @NotBlank
    @Pattern(regexp = "^(UYARI|ISLEM_KISITLAMASI|HESAP_ASKIYA_ALMA)$")
    String yaptirimTuru,

    Integer sureGun,

    @NotBlank
    @Size(max = 1000)
    String neden

) {}