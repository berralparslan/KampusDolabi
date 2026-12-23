package com.kampusdolabi.server.service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import java.sql.Statement;
import java.util.*;
import static com.kampusdolabi.server.service.CuzdanService.hata;
@Service
public class ReelsService {
    private final JdbcTemplate jdbc;private final ReelsVideoStorageService storage;private final CuzdanService hesap;
    public ReelsService(JdbcTemplate jdbc,ReelsVideoStorageService storage,CuzdanService hesap){this.jdbc=jdbc;this.storage=storage;this.hesap=hesap;}
    private static final String FROM=" FROM reels r JOIN kullanicilar k ON k.id=r.kullanici_id LEFT JOIN ilanlar i ON i.id=r.ilan_id ";
    private static final String VISIBLE="""
        r.aktif=TRUE AND r.admin_gizlendi=FALSE AND k.hesap_durumu='AKTIF' AND k.email_dogrulandi=TRUE
        AND (r.ilan_id IS NULL OR (i.admin_gizlendi=FALSE AND i.ilan_durumu='AKTIF' AND i.kullanici_id=r.kullanici_id))
        AND NOT EXISTS(SELECT 1 FROM kullanici_engelleri e WHERE (e.engelleyen_id=? AND e.engellenen_id=r.kullanici_id) OR(e.engelleyen_id=r.kullanici_id AND e.engellenen_id=?))
        """;
    private static final String SELECT="""
        SELECT r.id,r.kullanici_id AS kullaniciId,k.kullanici_adi AS kullaniciAdi,r.ilan_id AS ilanId,i.baslik AS ilanBaslik,r.sure_saniye AS sureSaniye,r.aciklama,r.yorumlar_acik AS yorumlarAcik,r.goruntulenme_sayisi AS goruntulenme,r.olusturma_tarihi AS olusturmaTarihi,
        (SELECT COUNT(*) FROM reels_favorileri f WHERE f.reels_id=r.id AND f.kullanici_id=?) AS favori
        """;
    private Map<String,Object> gorunur(int uid,int id){var l=jdbc.queryForList("SELECT r.id,r.dosya_yolu,r.yorumlar_acik"+FROM+" WHERE r.id=? AND "+VISIBLE,id,uid,uid);if(l.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Video bulunamadi.");return l.getFirst();}
    @Transactional(readOnly=true) public List<Map<String,Object>> akis(int uid,int sayfa){if(sayfa<0||sayfa>1000)throw hata(HttpStatus.BAD_REQUEST,"Gecersiz sayfa.");return jdbc.queryForList(SELECT+FROM+" WHERE "+VISIBLE+" ORDER BY r.id DESC LIMIT 20 OFFSET ?",uid,uid,uid,sayfa*20);}
    @Transactional(readOnly=true) public List<Map<String,Object>> favoriler(int uid){return jdbc.queryForList(SELECT+FROM+" JOIN reels_favorileri rf ON rf.reels_id=r.id AND rf.kullanici_id=? WHERE "+VISIBLE+" ORDER BY rf.eklenme_tarihi DESC LIMIT 100",uid,uid,uid,uid);}
    @Transactional public Map<String,Long> yukle(int uid,Integer ilanId,String aciklama,MultipartFile dosya){
        if(aciklama!=null&&aciklama.length()>500)throw hata(HttpStatus.BAD_REQUEST,"Aciklama cok uzun.");
        hesap.hesapKontrol(uid);Integer sira=null;
        if(ilanId!=null){var l=jdbc.queryForList("SELECT id FROM ilanlar WHERE id=? AND kullanici_id=? AND ilan_durumu='AKTIF' AND admin_gizlendi=FALSE FOR UPDATE",Integer.class,ilanId,uid);if(l.isEmpty())throw hata(HttpStatus.FORBIDDEN,"Kendi aktif ilaniniz gerekli.");var used=jdbc.queryForList("SELECT ilan_video_sirasi FROM reels WHERE ilan_id=?",Integer.class,ilanId);for(int i=1;i<=3;i++)if(!used.contains(i)){sira=i;break;}if(sira==null)throw hata(HttpStatus.CONFLICT,"Ilana en fazla 3 video eklenebilir.");}
        var v=storage.kaydet(dosya);TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){public void afterCompletion(int status){if(status!=STATUS_COMMITTED)storage.sil(v.ad());}});
        var key=new GeneratedKeyHolder();final Integer slot=sira;
        jdbc.update(c->{var p=c.prepareStatement("INSERT INTO reels(kullanici_id,ilan_id,dosya_yolu,dosya_boyutu,sure_saniye,aciklama,ilan_video_sirasi) VALUES (?,?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS);p.setInt(1,uid);p.setObject(2,ilanId);p.setString(3,v.ad());p.setLong(4,v.boyut());p.setBigDecimal(5,v.sure());p.setString(6,aciklama);p.setObject(7,slot);return p;},key);return Map.of("id",Objects.requireNonNull(key.getKey()).longValue());
    }
    @Transactional(readOnly=true) public FileSystemResource video(int uid,int id){return storage.oku((String)gorunur(uid,id).get("dosya_yolu"));}
    @Transactional public void goruntule(int uid,int id){gorunur(uid,id);jdbc.update("UPDATE reels SET goruntulenme_sayisi=goruntulenme_sayisi+1 WHERE id=?",id);}
    @Transactional public void favori(int uid,int id){gorunur(uid,id);jdbc.update("INSERT INTO reels_favorileri(kullanici_id,reels_id) VALUES (?,?) ON DUPLICATE KEY UPDATE reels_id=reels_favorileri.reels_id",uid,id);}
    @Transactional public void favoriSil(int uid,int id){jdbc.update("DELETE FROM reels_favorileri WHERE kullanici_id=? AND reels_id=?",uid,id);}
    @Transactional(readOnly=true) public List<Map<String,Object>> yorumlar(int uid,int id){gorunur(uid,id);return jdbc.queryForList("""
        SELECT y.id,y.kullanici_id AS kullaniciId,k.kullanici_adi AS kullaniciAdi,y.yorum,y.olusturma_tarihi AS olusturmaTarihi FROM reels_yorumlari y JOIN kullanicilar k ON k.id=y.kullanici_id WHERE y.reels_id=? AND y.gizlendi=FALSE AND y.silindi=FALSE AND y.admin_gizlendi=FALSE AND k.hesap_durumu='AKTIF' AND k.email_dogrulandi=TRUE AND NOT EXISTS(SELECT 1 FROM kullanici_engelleri e WHERE (e.engelleyen_id=? AND e.engellenen_id=y.kullanici_id) OR(e.engelleyen_id=y.kullanici_id AND e.engellenen_id=?)) ORDER BY y.id DESC LIMIT 100
        """,id,uid,uid);}
    @Transactional public void yorum(int uid,int id,String y){if(y==null||y.isBlank()||y.length()>500)throw hata(HttpStatus.BAD_REQUEST,"Gecersiz yorum.");gorunur(uid,id);if(!Boolean.TRUE.equals(jdbc.queryForObject("SELECT yorumlar_acik FROM reels WHERE id=?",Boolean.class,id)))throw hata(HttpStatus.FORBIDDEN,"Yorumlar kapali.");jdbc.update("INSERT INTO reels_yorumlari(reels_id,kullanici_id,yorum) VALUES (?,?,?)",id,uid,y.trim());}
    @Transactional public void yorumSil(int uid,int id,int yorum){if(jdbc.update("UPDATE reels_yorumlari SET silindi=TRUE WHERE id=? AND reels_id=? AND kullanici_id=?",yorum,id,uid)!=1)throw hata(HttpStatus.NOT_FOUND,"Yorum bulunamadi.");}
    @Transactional public void pasif(int uid,int id){if(jdbc.update("UPDATE reels SET aktif=FALSE WHERE id=? AND kullanici_id=?",id,uid)!=1)throw hata(HttpStatus.NOT_FOUND,"Video bulunamadi.");}

    @Transactional
    public Map<String,Object> kdBilgi(int uid,int id,String desc,Boolean comments,Integer listing){
        if(desc==null||desc.length()>500||comments==null||(listing!=null&&listing<1))
            throw hata(HttpStatus.BAD_REQUEST,"Açıklama en fazla 500 karakter olmalı.");
        hesap.hesapKontrol(uid);
        var own=jdbc.queryForList("SELECT ilan_id FROM reels WHERE id=? AND kullanici_id=? AND aktif=TRUE AND admin_gizlendi=FALSE FOR UPDATE",Integer.class,id,uid);
        if(own.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Düzenlenebilir video bulunamadı.");
        String name="";
        if(listing!=null){
            var names=jdbc.queryForList("SELECT baslik FROM ilanlar WHERE id=? AND kullanici_id=? AND ilan_durumu='AKTIF' AND admin_gizlendi=FALSE FOR UPDATE",String.class,listing,uid);
            if(names.isEmpty())throw hata(HttpStatus.FORBIDDEN,"Kendi aktif ilanını seç.");
            name=names.get(0);
        }
        if(Objects.equals(own.get(0),listing)){
            jdbc.update("UPDATE reels SET aciklama=?,yorumlar_acik=? WHERE id=? AND kullanici_id=?",desc.strip(),comments,id,uid);
        }else{
            Integer slot=null;
            if(listing!=null){
                var used=jdbc.queryForList("SELECT ilan_video_sirasi FROM reels WHERE ilan_id=? FOR UPDATE",Integer.class,listing);
                for(int i=1;i<=3;i++)if(!used.contains(i)){slot=i;break;}
                if(slot==null)throw hata(HttpStatus.CONFLICT,"Bu ilanda zaten 3 video var.");
            }
            jdbc.update("UPDATE reels SET aciklama=?,yorumlar_acik=?,ilan_id=?,ilan_video_sirasi=? WHERE id=? AND kullanici_id=?",desc.strip(),comments,listing,slot,id,uid);
        }
        Map<String,Object> out=new LinkedHashMap<>();
        out.put("aciklama",desc.strip());out.put("yorumlarAcik",comments);out.put("ilanId",listing);out.put("ilanBaslik",name);
        return out;
    }
}
