package com.kampusdolabi.server.dto.response;

public record EmailDogrulamaResponse(
    boolean basarili,
    String mesaj
) {
}