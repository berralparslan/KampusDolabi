package com.kampusdolabi.server.dto.response;

import java.time.LocalDateTime;

public record YaptirimResponse(
    Long id,
    Integer kullaniciId,
    Integer uygulayanAdminId,
    String yaptirimTuru,
    Integer sureGun,
    String neden,
    LocalDateTime baslangicTarihi,
    LocalDateTime bitisTarihi,
    String durum
) {}