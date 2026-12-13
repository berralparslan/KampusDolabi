package com.kampusdolabi.server.dto.response;

import java.time.LocalDateTime;

public record AdminKullaniciResponse(
    Integer id,
    String ad,
    String soyad,
    String kullaniciAdi,
    String email,
    String rol,
    String hesapDurumu,
    boolean emailDogrulandi,
    String fakulte,
    String bolum,
    Integer guvenPuani,
    LocalDateTime kayitTarihi
) {}