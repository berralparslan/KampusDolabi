package com.kampusdolabi.server.dto.response;

import java.time.LocalDateTime;

public record AdminOnayResponse(
    Long id,
    Integer talepEdenAdminId,
    Integer hedefKullaniciId,
    String talepTuru,
    String talepDetaylari,
    String gerekce,
    String durum,
    Integer kararVerenAdminId,
    String kararAciklamasi,
    LocalDateTime olusturmaTarihi,
    LocalDateTime kararTarihi
) {}