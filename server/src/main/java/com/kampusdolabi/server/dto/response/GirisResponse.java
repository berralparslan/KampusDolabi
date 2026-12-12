package com.kampusdolabi.server.dto.response;

public record GirisResponse(
    boolean basarili,
    Integer kullaniciId,
    String kullaniciAdi,
    String rol,
    boolean emailDogrulandi,
    String hesapDurumu,
    String mesaj
) {}