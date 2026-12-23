package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.BildirimService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;

@RestController
@RequestMapping("/api/bildirimler")
@PreAuthorize("hasRole('STUDENT')")
public class BildirimController {
    private final BildirimService service;
    public BildirimController(BildirimService service){this.service=service;}
    public record TercihRequest(Boolean aktif){}
    @GetMapping public List<Map<String,Object>> liste(@AuthenticationPrincipal OturumResponse o,@RequestParam(defaultValue="false") boolean sadeceOkunmamis){return service.liste(o.kullaniciId(),sadeceOkunmamis);}
    @GetMapping("/okunmamis") public Map<String,Long> sayi(@AuthenticationPrincipal OturumResponse o){return Map.of("sayi",service.okunmamis(o.kullaniciId()));}
    @PostMapping("/{id}/oku") public Map<String,Boolean> oku(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){service.oku(o.kullaniciId(),id);return Map.of("okundu",true);}
    @PostMapping("/tumunu-oku") public Map<String,Integer> tumunuOku(@AuthenticationPrincipal OturumResponse o){return Map.of("sayi",service.tumunuOku(o.kullaniciId()));}
    @PutMapping("/tercihler/mesaj") public Map<String,Boolean> tercih(@AuthenticationPrincipal OturumResponse o,@RequestBody TercihRequest r){
        if(r==null||r.aktif()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Aktif degeri gerekli.");
        service.mesajTercihi(o.kullaniciId(),r.aktif());return Map.of("aktif",r.aktif());
    }
}
