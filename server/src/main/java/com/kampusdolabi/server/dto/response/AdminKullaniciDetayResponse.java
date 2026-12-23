package com.kampusdolabi.server.dto.response;

import java.time.LocalDateTime;

public record AdminKullaniciDetayResponse(
    AdminKullaniciResponse kullanici,
    Integer hataliGirisSayisi,
    LocalDateTime kilitBitisTarihi,
    LocalDateTime sonBasariliGiris,
    Integer aktifYaptirimSayisi
) {}