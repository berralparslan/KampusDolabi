package com.kampusdolabi.server.dto.response;

public record GirisResponse(
    boolean basarili,
    Integer kullaniciId,
    String kullaniciAdi,
    String rol,
    boolean emailDogrulandi,
    String hesapDurumu,
    String mesaj,
    String token,
    boolean otpGerekli,
    String dogrulamaToken
) {

    public GirisResponse(
            boolean basarili,
            Integer kullaniciId,
            String kullaniciAdi,
            String rol,
            boolean emailDogrulandi,
            String hesapDurumu,
            String mesaj,
            String token) {

        this(
            basarili,
            kullaniciId,
            kullaniciAdi,
            rol,
            emailDogrulandi,
            hesapDurumu,
            mesaj,
            token,
            false,
            null
        );
    }

    public GirisResponse(
            boolean basarili,
            Integer kullaniciId,
            String kullaniciAdi,
            String rol,
            boolean emailDogrulandi,
            String hesapDurumu,
            String mesaj) {

        this(
            basarili,
            kullaniciId,
            kullaniciAdi,
            rol,
            emailDogrulandi,
            hesapDurumu,
            mesaj,
            null
        );
    }
}