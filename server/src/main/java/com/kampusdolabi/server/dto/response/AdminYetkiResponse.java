package com.kampusdolabi.server.dto.response;

import java.util.List;

public record AdminYetkiResponse(
    int kullaniciId,
    String rol,
    List<Integer> yetkiler,
    List<String> yetkiKodlari
) {}