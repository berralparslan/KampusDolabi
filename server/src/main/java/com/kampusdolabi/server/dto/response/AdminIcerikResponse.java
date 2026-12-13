package com.kampusdolabi.server.dto.response;

import java.time.LocalDateTime;

public record AdminIcerikResponse(
    Integer id,
    String icerikTuru,
    Integer kullaniciId,
    String kullaniciAdi,
    Integer bagliIcerikId,
    String baslik,
    String aciklama,
    String mevcutDurum,
    boolean adminGizlendi,
    LocalDateTime olusturmaTarihi
) {}