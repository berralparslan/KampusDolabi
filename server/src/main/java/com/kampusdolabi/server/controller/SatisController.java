package com.kampusdolabi.server.controller;
import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.SatisService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/satis")
@PreAuthorize("hasRole('STUDENT')")
public class SatisController {
    private final SatisService service;
    public SatisController(SatisService service){this.service=service;}
    @GetMapping("/siparisler") public List<Map<String,Object>> liste(@AuthenticationPrincipal OturumResponse o){return service.liste(o.kullaniciId());}
    @PostMapping("/ilanlar/{ilanId}/satin-al") public SatisService.Siparis satinAl(@AuthenticationPrincipal OturumResponse o,@PathVariable int ilanId){return service.satinAl(o.kullaniciId(),ilanId);}
    @PostMapping("/siparisler/{id}/teslim-et") public SatisService.Siparis teslim(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){return service.teslimEt(o.kullaniciId(),id);}
    @PostMapping("/siparisler/{id}/onayla") public SatisService.Siparis onayla(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){return service.onayla(o.kullaniciId(),id);}
    @PostMapping("/siparisler/{id}/iptal") public SatisService.Siparis iptal(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){return service.iptal(o.kullaniciId(),id);}
}
