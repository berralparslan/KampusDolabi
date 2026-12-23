package com.kampusdolabi.server.dto.request;

import jakarta.validation.constraints.*;

public record YaptirimKaldirRequest(

    @NotBlank
    @Size(max = 1000)
    String gerekce

) {}