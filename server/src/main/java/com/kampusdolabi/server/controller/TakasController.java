package com.kampusdolabi.server.controller;
import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.TakasService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
@RestController
@RequestMapping("/api/takas")
@PreAuthorize("hasRole('STUDENT')")
public class TakasController {
    private final TakasService service;
    public TakasController(TakasService service){this.service=service;}
    public record TeklifRequest(Integer verenIlanId,Integer isteyenIlanId,String mesaj){}
    @GetMapping("/teklifler") public List<Map<String,Object>> liste(@AuthenticationPrincipal OturumResponse o){return service.liste(o.kullaniciId());}
    @PostMapping("/teklifler") @ResponseStatus(HttpStatus.CREATED) public Map<String,Long> teklif(@AuthenticationPrincipal OturumResponse o,@RequestBody TeklifRequest r){if(r==null||r.verenIlanId()==null||r.isteyenIlanId()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Ilanlar gerekli.");return Map.of("id",service.olustur(o.kullaniciId(),r.verenIlanId(),r.isteyenIlanId(),r.mesaj()));}
    @PostMapping("/teklifler/{id}/kabul") public Map<String,Long> kabul(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){return Map.of("islemId",service.kabul(o.kullaniciId(),id));}
    @PostMapping("/teklifler/{id}/reddet") @ResponseStatus(HttpStatus.NO_CONTENT) public void reddet(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){service.reddet(o.kullaniciId(),id);}
    @PostMapping("/teklifler/{id}/iptal") @ResponseStatus(HttpStatus.NO_CONTENT) public void iptal(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){service.vazgec(o.kullaniciId(),id);}
    @PostMapping("/islemler/{id}/onay") public Map<String,String> onay(@AuthenticationPrincipal OturumResponse o,@PathVariable long id){return Map.of("durum",service.onay(o.kullaniciId(),id));}
}
