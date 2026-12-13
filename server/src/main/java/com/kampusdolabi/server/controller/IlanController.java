package com.kampusdolabi.server.controller;
import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.IlanService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.*;
import java.util.*;

@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('STUDENT')")
public class IlanController {
    private final IlanService service;
    public IlanController(IlanService service){this.service=service;}
    public record DurumRequest(boolean aktif){}
    public record YorumRequest(String yorum){}
    @GetMapping("/kategoriler") public List<Map<String,Object>> kategoriler(){return service.kategoriler();}
    @GetMapping("/markalar") public List<Map<String,Object>> markalar(){return service.markalar();}
    @GetMapping("/ilanlar") public List<Map<String,Object>> liste(@AuthenticationPrincipal OturumResponse o,@RequestParam(required=false) String arama,@RequestParam(required=false) Integer altKategoriId,@RequestParam(required=false) String tur,@RequestParam(defaultValue="0") int sayfa){return service.liste(o.kullaniciId(),arama,altKategoriId,tur,sayfa);}
    @GetMapping("/ilanlarim") public List<Map<String,Object>> benim(@AuthenticationPrincipal OturumResponse o){return service.benim(o.kullaniciId());}
    @GetMapping("/ilanlar/{id}") public Map<String,Object> detay(@AuthenticationPrincipal OturumResponse o,@PathVariable int id){return service.detay(o.kullaniciId(),id);}
    @PostMapping("/ilanlar") @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> olustur(@AuthenticationPrincipal OturumResponse o,@RequestBody IlanService.IlanRequest r){return service.olustur(o.kullaniciId(),r);}
    @PutMapping("/ilanlar/{id}") public Map<String,Object> guncelle(@AuthenticationPrincipal OturumResponse o,@PathVariable int id,@RequestBody IlanService.IlanRequest r){return service.guncelle(o.kullaniciId(),id,r);}
    @PatchMapping("/ilanlar/{id}/durum") public Map<String,Object> durum(@AuthenticationPrincipal OturumResponse o,@PathVariable int id,@RequestBody DurumRequest r){return service.durum(o.kullaniciId(),id,r.aktif());}
    @GetMapping("/favorilerim/ilanlar") public List<Map<String,Object>> favoriler(@AuthenticationPrincipal OturumResponse o){return service.favoriler(o.kullaniciId());}
    @PostMapping("/ilanlar/{id}/favori") @ResponseStatus(HttpStatus.NO_CONTENT) public void favori(@AuthenticationPrincipal OturumResponse o,@PathVariable int id){service.favori(o.kullaniciId(),id);}
    @DeleteMapping("/ilanlar/{id}/favori") @ResponseStatus(HttpStatus.NO_CONTENT) public void favoriSil(@AuthenticationPrincipal OturumResponse o,@PathVariable int id){service.favoriSil(o.kullaniciId(),id);}
    @GetMapping("/ilanlar/{id}/yorumlar") public List<Map<String,Object>> yorumlar(@AuthenticationPrincipal OturumResponse o,@PathVariable int id){return service.yorumlar(o.kullaniciId(),id);}
    @PostMapping("/ilanlar/{id}/yorumlar") @ResponseStatus(HttpStatus.CREATED) public void yorumEkle(@AuthenticationPrincipal OturumResponse o,@PathVariable int id,@RequestBody YorumRequest r){service.yorumEkle(o.kullaniciId(),id,r.yorum());}
    @DeleteMapping("/ilanlar/{id}/yorumlar/{yorumId}") @ResponseStatus(HttpStatus.NO_CONTENT) public void yorumSil(@AuthenticationPrincipal OturumResponse o,@PathVariable int id,@PathVariable int yorumId){service.yorumSil(o.kullaniciId(),id,yorumId);}
    @PostMapping(value="/ilanlar/{id}/fotograflar",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public Map<String,Object> fotografEkle(@AuthenticationPrincipal OturumResponse o,@PathVariable int id,@RequestParam("dosya") MultipartFile dosya){return service.fotografEkle(o.kullaniciId(),id,dosya);}
    @GetMapping(value="/ilanlar/{id}/fotograflar/{fotoId}",produces=MediaType.IMAGE_PNG_VALUE) public ResponseEntity<byte[]> fotograf(@AuthenticationPrincipal OturumResponse o,@PathVariable int id,@PathVariable int fotoId){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG).body(service.fotograf(o.kullaniciId(),id,fotoId));}
    @DeleteMapping("/ilanlar/{id}/fotograflar/{fotoId}") @ResponseStatus(HttpStatus.NO_CONTENT) public void fotografSil(@AuthenticationPrincipal OturumResponse o,@PathVariable int id,@PathVariable int fotoId){service.fotografSil(o.kullaniciId(),id,fotoId);}
}
