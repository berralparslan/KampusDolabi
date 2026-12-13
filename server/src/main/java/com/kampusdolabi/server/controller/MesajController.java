package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.MesajService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;

@RestController
@RequestMapping("/api/sohbetler")
@PreAuthorize("hasRole('STUDENT')")
public class MesajController {
    private final MesajService service;
    public MesajController(MesajService service){this.service=service;}
    public record AcRequest(Integer kullaniciId){}
    public record MesajRequest(String icerik){}
    public record SessizRequest(Boolean aktif){}
    @GetMapping public List<Map<String,Object>> liste(@AuthenticationPrincipal OturumResponse o){return service.liste(o.kullaniciId());}
    @PostMapping public MesajService.Sohbet ac(@AuthenticationPrincipal OturumResponse o,@RequestBody AcRequest r){
        if(r==null||r.kullaniciId()==null||r.kullaniciId()<=0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Kullanici gerekli.");
        return service.ac(o.kullaniciId(),r.kullaniciId());
    }
    @GetMapping("/{id}/mesajlar") public List<Map<String,Object>> mesajlar(@AuthenticationPrincipal OturumResponse o,@PathVariable long id,@RequestParam(required=false) Long onceki){return service.mesajlar(o.kullaniciId(),id,onceki);}
    @PostMapping("/{id}/mesajlar") public MesajService.Mesaj gonder(@AuthenticationPrincipal OturumResponse o,@PathVariable long id,@RequestBody MesajRequest r){return service.gonder(o.kullaniciId(),id,r==null?null:r.icerik());}
    @PostMapping("/{id}/oku") public Map<String,Boolean> oku(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){service.oku(o.kullaniciId(),id);return Map.of("okundu",true);}
    @PutMapping("/{id}/sessiz") public Map<String,Boolean> sessiz(@AuthenticationPrincipal OturumResponse o,@PathVariable long id,@RequestBody SessizRequest r){
        if(r==null||r.aktif()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Aktif degeri gerekli.");
        service.sessiz(o.kullaniciId(),id,r.aktif());return Map.of("aktif",r.aktif());
    }
}
