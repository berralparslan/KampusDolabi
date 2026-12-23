package com.kampusdolabi.server.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.http.HttpStatus;
import java.sql.Statement;
import java.util.*;
import static com.kampusdolabi.server.service.CuzdanService.hata;

@Service
public class MesajService {
    private final JdbcTemplate jdbc;
    private final CuzdanService hesap;
    private final BildirimService bildirim;
    public MesajService(JdbcTemplate jdbc,CuzdanService hesap,BildirimService bildirim){this.jdbc=jdbc;this.hesap=hesap;this.bildirim=bildirim;}
    public record Sohbet(long id,int kullanici1Id,int kullanici2Id){}
    public record Mesaj(long id,long sohbetId,int gonderenId,String icerik){}
    private Sohbet sohbet(int id,long no,boolean kilit){
        var sonuc=jdbc.query("SELECT id,kullanici1_id,kullanici2_id FROM sohbetler WHERE id=? AND (kullanici1_id=? OR kullanici2_id=?)"+(kilit?" FOR UPDATE":""),
            (rs,n)->new Sohbet(rs.getLong(1),rs.getInt(2),rs.getInt(3)),no,id,id);
        if(sonuc.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Sohbet bulunamadi.");
        return sonuc.getFirst();
    }
    private void iletisimKontrol(int a,int b){
        if(a==b)throw hata(HttpStatus.BAD_REQUEST,"Kendine sohbet acamazsin.");
        hesap.hesapKontrol(Math.min(a,b));hesap.hesapKontrol(Math.max(a,b));
        if(!jdbc.queryForList("SELECT engelleyen_id FROM kullanici_engelleri WHERE (engelleyen_id=? AND engellenen_id=?) OR (engelleyen_id=? AND engellenen_id=?) FOR UPDATE",Integer.class,a,b,b,a).isEmpty())
            throw hata(HttpStatus.FORBIDDEN,"Bu kullanici ile mesajlasilamaz.");
    }
    @Transactional
    public Sohbet ac(int id,int diger){
        iletisimKontrol(id,diger);
        int a=Math.min(id,diger),b=Math.max(id,diger);
        jdbc.update("INSERT INTO sohbetler(kullanici1_id,kullanici2_id) VALUES (?,?) ON DUPLICATE KEY UPDATE kullanici1_id=sohbetler.kullanici1_id",a,b);
        long no=jdbc.queryForObject("SELECT id FROM sohbetler WHERE kullanici1_id=? AND kullanici2_id=? FOR UPDATE",Long.class,a,b);
        for(int k:new int[]{a,b})jdbc.update("INSERT INTO sohbet_katilimcilari(sohbet_id,kullanici_id) VALUES (?,?) ON DUPLICATE KEY UPDATE sohbet_id=sohbet_katilimcilari.sohbet_id",no,k);
        return new Sohbet(no,a,b);
    }
    @Transactional(readOnly=true)
    public List<Map<String,Object>> liste(int id){
        return jdbc.queryForList("""
            SELECT s.id,k.id AS diger_kullanici_id,k.kullanici_adi,s.son_mesaj_tarihi,
              sk.sessize_alindi,sk.son_okuma_tarihi,
              (SELECT COUNT(*) FROM bildirimler b WHERE b.kullanici_id=sk.kullanici_id AND b.bildirim_turu='MESAJ'
                  AND b.hedef_turu='SOHBET' AND b.hedef_id=s.id AND b.okundu=FALSE) AS okunmamis_bildirim_sayisi
            FROM sohbetler s JOIN sohbet_katilimcilari sk ON sk.sohbet_id=s.id AND sk.kullanici_id=?
            JOIN kullanicilar k ON k.id=CASE WHEN s.kullanici1_id=? THEN s.kullanici2_id ELSE s.kullanici1_id END
            WHERE (s.kullanici1_id=? OR s.kullanici2_id=?) AND sk.arsivlendi=FALSE
            ORDER BY sk.sabitlendi DESC,s.son_mesaj_tarihi DESC,s.id DESC LIMIT 100
            """,id,id,id,id);
    }
    @Transactional(readOnly=true)
    public List<Map<String,Object>> mesajlar(int id,long no,Long onceki){
        sohbet(id,no,false);
        if(onceki!=null && onceki<=0)throw hata(HttpStatus.BAD_REQUEST,"Gecersiz sayfalama.");
        return jdbc.queryForList("""
            SELECT id,sohbet_id,gonderen_id,mesaj_turu,CASE WHEN geri_alindi THEN NULL ELSE icerik END AS icerik,
              gonderilme_tarihi,geri_alindi,duzenleme_tarihi
            FROM mesajlar WHERE sohbet_id=? AND id<? ORDER BY id DESC LIMIT 100
            """,no,onceki==null?Long.MAX_VALUE:onceki);
    }
    @Transactional
    public Mesaj gonder(int id,long no,String metin){
        if(metin==null || metin.isBlank() || metin.length()>2000)throw hata(HttpStatus.BAD_REQUEST,"Mesaj 1-2000 karakter olmali.");
        var s=sohbet(id,no,false);
        int diger=s.kullanici1Id()==id?s.kullanici2Id():s.kullanici1Id();
        iletisimKontrol(id,diger);sohbet(id,no,true);
        String icerik=metin.strip();
        var key=new GeneratedKeyHolder();
        jdbc.update(c->{var p=c.prepareStatement("INSERT INTO mesajlar(sohbet_id,gonderen_id,mesaj_turu,icerik) VALUES (?,?,'METIN',?)",Statement.RETURN_GENERATED_KEYS);
            p.setLong(1,no);p.setInt(2,id);p.setString(3,icerik);return p;},key);
        long mesaj=Objects.requireNonNull(key.getKey()).longValue();
        jdbc.update("UPDATE sohbetler SET son_mesaj_tarihi=NOW() WHERE id=?",no);
        bildirim.mesajBildir(diger,id,no);
        return new Mesaj(mesaj,no,id,icerik);
    }
    @Transactional
    public void oku(int id,long no){
        sohbet(id,no,true);
        jdbc.update("UPDATE sohbet_katilimcilari SET son_okuma_tarihi=NOW() WHERE sohbet_id=? AND kullanici_id=?",no,id);
        jdbc.update("UPDATE bildirimler SET okundu=TRUE,okunma_tarihi=NOW() WHERE kullanici_id=? AND bildirim_turu='MESAJ' AND hedef_turu='SOHBET' AND hedef_id=? AND okundu=FALSE",id,no);
    }
    @Transactional
    public void sessiz(int id,long no,boolean aktif){
        sohbet(id,no,true);
        jdbc.update("UPDATE sohbet_katilimcilari SET sessize_alindi=? WHERE sohbet_id=? AND kullanici_id=?",aktif,no,id);
    }
}
