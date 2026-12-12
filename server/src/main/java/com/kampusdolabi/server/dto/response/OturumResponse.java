package com.kampusdolabi.server.dto.response;

public record OturumResponse(
    int oturumId,
    int kullaniciId,
    String kullaniciAdi,
    String rol,
    boolean emailDogrulandi,
    String hesapDurumu,
    boolean beniHatirla,
    String sonGecerlilikTarihi
) {}