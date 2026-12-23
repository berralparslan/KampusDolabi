package com.kampusdolabi.server.controller;
import com.kampusdolabi.server.dto.response.OturumResponse;
import com.kampusdolabi.server.service.ReelsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import java.util.*;
@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('STUDENT')")
public class ReelsController {
    private final ReelsService s;public ReelsController(ReelsService s){this.s=s;}
    public record YorumRequest(String yorum){}
    @GetMapping({"/reels","/kesfet"}) public List<Map<String,Object>> akis(@AuthenticationPrincipal OturumResponse o,@RequestParam(defaultValue="0") int sayfa){return s.akis(o.kullaniciId(),sayfa);}
    @GetMapping("/favorilerim/reels") public List<Map<String,Object>> favoriler(@AuthenticationPrincipal OturumResponse o){return s.favoriler(o.kullaniciId());}
    @PostMapping(value="/reels",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED) public Map<String,Long> yukle(@AuthenticationPrincipal OturumResponse o,@RequestParam(required=false) Integer ilanId,@RequestParam(required=false) String aciklama,@RequestParam("dosya") MultipartFile dosya){return s.yukle(o.kullaniciId(),ilanId,aciklama,dosya);}
    @GetMapping(value="/reels/{id}/video",produces="video/mp4") public ResponseEntity<Resource> video(@AuthenticationPrincipal OturumResponse o,@PathVariable int id){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.parseMediaType("video/mp4")).body(s.video(o.kullaniciId(),id));}
    @PostMapping("/reels/{id}/goruntule") @ResponseStatus(HttpStatus.NO_CONTENT) public void goruntule(@AuthenticationPrincipal OturumResponse o,@PathVariable int id){s.goruntule(o.kullaniciId(),id);}
    @PostMapping("/reels/{id}/favori") @ResponseStatus(HttpStatus.NO_CONTENT) public void favori(@AuthenticationPrincipal OturumResponse o,@PathVariable int id){s.favori(o.kullaniciId(),id);}
    @DeleteMapping("/reels/{id}/favori") @ResponseStatus(HttpStatus.NO_CONTENT) public void favoriSil(@AuthenticationPrincipal OturumResponse o,@PathVariable int id){s.favoriSil(o.kullaniciId(),id);}
    @GetMapping("/reels/{id}/yorumlar") public List<Map<String,Object>> yorumlar(@AuthenticationPrincipal OturumResponse o,@PathVariable int id){return s.yorumlar(o.kullaniciId(),id);}
    @PostMapping("/reels/{id}/yorumlar") @ResponseStatus(HttpStatus.CREATED) public void yorum(@AuthenticationPrincipal OturumResponse o,@PathVariable int id,@RequestBody YorumRequest r){s.yorum(o.kullaniciId(),id,r.yorum());}
    @DeleteMapping("/reels/{id}/yorumlar/{yorumId}") @ResponseStatus(HttpStatus.NO_CONTENT) public void yorumSil(@AuthenticationPrincipal OturumResponse o,@PathVariable int id,@PathVariable int yorumId){s.yorumSil(o.kullaniciId(),id,yorumId);}
    @DeleteMapping("/reels/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void pasif(@AuthenticationPrincipal OturumResponse o,@PathVariable int id){s.pasif(o.kullaniciId(),id);}

    public record KdBilgi(String aciklama,Boolean yorumlarAcik,Integer ilanId){}
    @PutMapping("/reels/{id}/bilgi")
    public Map<String,Object> kdDuzenle(@AuthenticationPrincipal OturumResponse o,@PathVariable("id") int id,@RequestBody KdBilgi form){
        return s.kdBilgi(o.kullaniciId(),id,form.aciklama(),form.yorumlarAcik(),form.ilanId());
    }
}
