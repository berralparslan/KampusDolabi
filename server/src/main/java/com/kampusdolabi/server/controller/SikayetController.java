package com.kampusdolabi.server.controller;
import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.SikayetService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/sikayetler")
public class SikayetController {
    private final SikayetService service;
    public SikayetController(SikayetService service){this.service=service;}
    public record SikayetRequest(int sikayetEdilenId,Integer ilanId,String sikayetTuru,String aciklama){}
    public record ItirazRequest(String aciklama){}
    @GetMapping @PreAuthorize("hasAnyRole('STUDENT','RESTRICTED_STUDENT')")
    public List<Map<String,Object>> liste(@AuthenticationPrincipal OturumResponse o){return service.liste(o.kullaniciId());}
    @PostMapping @PreAuthorize("hasRole('STUDENT')")
    public Map<String,Long> olustur(@AuthenticationPrincipal OturumResponse o,@RequestBody SikayetRequest r){return Map.of("id",service.olustur(o.kullaniciId(),r.sikayetEdilenId(),r.ilanId(),r.sikayetTuru(),r.aciklama()));}
    @PostMapping("/{id}/itiraz") @PreAuthorize("hasAnyRole('STUDENT','RESTRICTED_STUDENT')")
    public Map<String,Long> itiraz(@AuthenticationPrincipal OturumResponse o,@PathVariable long id,@RequestBody ItirazRequest r){return Map.of("id",service.itirazEt(o.kullaniciId(),id,r.aciklama()));}
}
