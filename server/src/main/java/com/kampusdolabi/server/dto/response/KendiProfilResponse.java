package com.kampusdolabi.server.dto.response;

import java.math.BigDecimal;

public record KendiProfilResponse(
    ProfilResponse profil,
    String ad,
    String soyad,
    String email,
    String fakulte,
    String bolum,
    Integer boyCm,
    BigDecimal kiloKg,
    boolean favorilerGizli,
    boolean emailDogrulandi
) {}