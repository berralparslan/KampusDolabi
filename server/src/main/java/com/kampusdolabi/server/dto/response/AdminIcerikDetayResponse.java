package com.kampusdolabi.server.dto.response;

import java.util.List;
import java.util.Map;

public record AdminIcerikDetayResponse(
    AdminIcerikResponse icerik,
    Map<String, Object> ekBilgiler,
    List<Map<String, Object>> fotograflar
) {}