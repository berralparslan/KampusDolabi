package com.kampusdolabi.server.dto.response;

public record AdminOtpResponse(
    boolean basarili,
    Integer kullaniciId,
    String kullaniciAdi,
    String rol,
    String mesaj,
    String token
) {}