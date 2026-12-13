package com.kampusdolabi.server.controller;
import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.SikayetService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminSikayetController {
    private final SikayetService service;
    public AdminSikayetController(SikayetService service){this.service=service;}
    public record KararRequest(String karar,String aciklama){}
    public record ItirazKararRequest(String karar,String yeniKarar,String aciklama){}
    @GetMapping("/sikayetler") @PreAuthorize("hasAuthority('ADMIN_PERMISSION_SIKAYET_YONET')")
    public List<Map<String,Object>> liste(@AuthenticationPrincipal OturumResponse o){return service.adminListe(o.kullaniciId(),o.rol());}
    @PostMapping("/sikayetler/{id}/incele") @PreAuthorize("hasAuthority('ADMIN_PERMISSION_SIKAYET_YONET')")
    public void incele(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){service.incele(o.kullaniciId(),o.rol(),id);}
    @PostMapping("/sikayetler/{id}/karar") @PreAuthorize("hasAuthority('ADMIN_PERMISSION_SIKAYET_YONET')")
    public Map<String,Long> karar(@AuthenticationPrincipal OturumResponse o,@PathVariable long id,@RequestBody KararRequest r){return Map.of("id",service.kararVer(o.kullaniciId(),o.rol(),id,r.karar(),r.aciklama()));}
    @GetMapping("/itirazlar") @PreAuthorize("hasAuthority('ADMIN_PERMISSION_ITIRAZ_YONET')")
    public List<Map<String,Object>> itirazlar(@AuthenticationPrincipal OturumResponse o){return service.itirazListe(o.kullaniciId(),o.rol());}
    @PostMapping("/itirazlar/{id}/karar") @PreAuthorize("hasAuthority('ADMIN_PERMISSION_ITIRAZ_YONET')")
    public Map<String,Long> itirazKarar(@AuthenticationPrincipal OturumResponse o,@PathVariable long id,@RequestBody ItirazKararRequest r){return Map.of("id",service.itirazKarar(o.kullaniciId(),o.rol(),id,r.karar(),r.yeniKarar(),r.aciklama()));}
}
