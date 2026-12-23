package com.kampusdolabi.server.dto.response;

import java.util.List;

public record ProfilResponse(
    Integer kullaniciId,
    String kullaniciAdi,
    String profilFotografi,
    String biyografi,
    Integer guvenPuani,
    List<RozetResponse> rozetler
) {}