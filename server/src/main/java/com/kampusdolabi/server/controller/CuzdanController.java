package com.kampusdolabi.server.controller;
import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.CuzdanService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/cuzdan")
@PreAuthorize("hasRole('STUDENT')")
public class CuzdanController {
    private final CuzdanService service;
    public CuzdanController(CuzdanService service){this.service=service;}
    public record YuklemeRequest(BigDecimal tutar,String istekId){}
    @GetMapping public CuzdanService.Cuzdan getir(@AuthenticationPrincipal OturumResponse o){return service.getir(o.kullaniciId());}
    @GetMapping("/hareketler") public List<Map<String,Object>> hareketler(@AuthenticationPrincipal OturumResponse o){return service.hareketler(o.kullaniciId());}
    @PostMapping("/yukle") public CuzdanService.Cuzdan yukle(@AuthenticationPrincipal OturumResponse o,@RequestBody YuklemeRequest r){return service.yukle(o.kullaniciId(),r.tutar(),r.istekId());}
}
