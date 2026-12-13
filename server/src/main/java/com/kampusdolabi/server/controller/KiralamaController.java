package com.kampusdolabi.server.controller;

import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.KiralamaService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/kiralama")
public class KiralamaController {
    private final KiralamaService service;
    public KiralamaController(KiralamaService service){this.service=service;}
    public record TalepRequest(LocalDate baslangic,LocalDate bitis,String mesaj){}
    public record KodRequest(String kod){}
    @GetMapping("/talepler") public List<Map<String,Object>> liste(@AuthenticationPrincipal OturumResponse o){return service.liste(o.kullaniciId());}
    @PostMapping("/ilanlar/{id}/talep") public KiralamaService.Talep talep(@AuthenticationPrincipal OturumResponse o,@PathVariable int id,@RequestBody TalepRequest r){return service.talepOlustur(o.kullaniciId(),id,r.baslangic(),r.bitis(),r.mesaj());}
    @PostMapping("/talepler/{id}/kabul") public KiralamaService.Islem kabul(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){return service.kabul(o.kullaniciId(),id);}
    @PostMapping("/talepler/{id}/reddet") public KiralamaService.Talep reddet(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){return service.reddet(o.kullaniciId(),id);}
    @PostMapping("/islemler/{id}/ode") public KiralamaService.Islem ode(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){return service.ode(o.kullaniciId(),id);}
    @PostMapping("/islemler/{id}/iptal") public KiralamaService.Islem iptal(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){return service.iptal(o.kullaniciId(),id);}
    @PostMapping("/islemler/{id}/{tur}/kod") public KiralamaService.Kod kod(@AuthenticationPrincipal OturumResponse o,@PathVariable long id,@PathVariable String tur){return service.kodOlustur(o.kullaniciId(),id,tur);}
    @PostMapping("/islemler/{id}/{tur}/onay") public KiralamaService.Islem onay(@AuthenticationPrincipal OturumResponse o,@PathVariable long id,@PathVariable String tur,@RequestBody KodRequest r){return service.kodOnayla(o.kullaniciId(),id,tur,r.kod());}
}
