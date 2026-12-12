package com.kampusdolabi.server.dto.response;

public record KayitResponse(
    Integer kullaniciId,
    String kullaniciAdi,
    boolean emailDogrulandi,
    String mesaj
) {
}
