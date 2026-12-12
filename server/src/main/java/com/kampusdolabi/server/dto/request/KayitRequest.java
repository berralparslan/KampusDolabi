package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;

public record KayitRequest(

    @NotBlank
    @Size(max = 100)
    String ad,

    @NotBlank
    @Size(max = 100)
    String soyad,

    @NotBlank
    @Pattern(regexp = "^[a-zA-Z0-9_]{3,20}$")
    String kullaniciAdi,

    @NotBlank
    @Email
    @Size(max = 254)
    String email,

    @NotBlank
    @Size(min = 8, max = 72)
    String sifre,

    @NotBlank
    String sifreTekrar,

    @NotNull
    @Positive
    Integer fakulteId,

    @NotNull
    @Positive
    Integer bolumId,

    @AssertTrue
    boolean kosullarKabulEdildi

) {
}
