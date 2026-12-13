package com.kampusdolabi.server.dto.response;

public record RozetResponse(
    Integer id,
    String rozetKodu,
    String ad,
    String aciklama,
    String ikonYolu
) {}