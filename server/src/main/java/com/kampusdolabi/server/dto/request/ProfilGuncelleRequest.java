package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProfilGuncelleRequest(

    @Size(max = 200)
    String biyografi,

    @Min(50)
    @Max(250)
    Integer boyCm,

    @DecimalMin("20.00")
    @DecimalMax("350.00")
    @Digits(integer = 3, fraction = 2)
    BigDecimal kiloKg,

    @NotNull
    Boolean favorilerGizli

) {}