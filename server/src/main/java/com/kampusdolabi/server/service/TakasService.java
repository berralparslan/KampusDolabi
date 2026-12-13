package com.kampusdolabi.server.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import java.sql.Statement;
import java.math.BigDecimal;
import java.util.*;
import static com.kampusdolabi.server.service.CuzdanService.hata;

@Service
public class TakasService {
    private final JdbcTemplate jdbc;
    private final CuzdanService hesap;
    public TakasService(JdbcTemplate jdbc,CuzdanService hesap){this.jdbc=jdbc;this.hesap=hesap;}
    private record Ilan(int id,int sahip,String baslik,BigDecimal deger,String durum,boolean aktif,boolean gizli){}
    private record Teklif(long id,int eden,int alan,String durum){}
    private record Islem(long id,long teklif,String durum){}
    private long ekle(String sql,Object... args){
        var key=new GeneratedKeyHolder();
        jdbc.update(c->{var p=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS);for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);return p;},key);
        return Objects.requireNonNull(key.getKey()).longValue();
    }
    private void kontrol(boolean b,String m){if(!b)throw hata(HttpStatus.CONFLICT,m);}
    private void taraf(Teklif t,int uid){if(uid!=t.eden()&&uid!=t.alan())throw hata(HttpStatus.NOT_FOUND,"Takas bulunamadi.");}
    private void rol(boolean b){if(!b)throw hata(HttpStatus.FORBIDDEN,"Bu islemi yapamazsiniz.");}
    private void uygunHesaplar(int a,int b){
        hesap.hesapKontrol(Math.min(a,b));hesap.hesapKontrol(Math.max(a,b));
        rol(jdbc.queryForObject("SELECT COUNT(*) FROM kullanici_engelleri WHERE (engelleyen_id=? AND engellenen_id=?) OR (engelleyen_id=? AND engellenen_id=?)",Integer.class,a,b,b,a)==0);
    }
    private Ilan ilan(int id){
        var l=jdbc.query("SELECT i.id,i.kullanici_id,i.baslik,t.tahmini_deger,i.ilan_durumu,t.aktif,i.admin_gizlendi FROM ilanlar i JOIN ilan_takas t ON t.ilan_id=i.id WHERE i.id=? FOR UPDATE",(r,n)->new Ilan(r.getInt(1),r.getInt(2),r.getString(3),r.getBigDecimal(4),r.getString(5),r.getBoolean(6),r.getBoolean(7)),id);
        if(l.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Takas ilani bulunamadi.");return l.getFirst();
    }
    private Map<Integer,Ilan> ilanlar(int a,int b){
        if(a<=0||b<=0||a==b)throw hata(HttpStatus.BAD_REQUEST,"Iki farkli ilan gerekli.");
        int x=Math.min(a,b),y=Math.max(a,b);return Map.of(x,ilan(x),y,ilan(y));
    }
    private void uygun(Ilan i){kontrol(i.aktif()&&!i.gizli()&&i.durum().equals("AKTIF"),"Ilan takasa uygun degil.");}
    private Teklif teklif(long id,boolean lock){
        var l=jdbc.query("SELECT id,teklif_eden_id,teklif_alan_id,durum FROM takas_teklifleri WHERE id=?"+(lock?" FOR UPDATE":""),(r,n)->new Teklif(r.getLong(1),r.getInt(2),r.getInt(3),r.getString(4)),id);
        if(l.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Teklif bulunamadi.");return l.getFirst();
    }
    private Islem islem(long id){
        var l=jdbc.query("SELECT id,takas_teklif_id,durum FROM takas_islemleri WHERE id=? FOR UPDATE",(r,n)->new Islem(r.getLong(1),r.getLong(2),r.getString(3)),id);
        if(l.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Takas bulunamadi.");return l.getFirst();
    }
    @Transactional(readOnly=true)
    public List<Map<String,Object>> liste(int uid){return jdbc.queryForList("""
        SELECT t.id,t.teklif_eden_id AS teklifEdenId,t.teklif_alan_id AS teklifAlanId,t.mesaj,t.durum,t.son_gecerlilik_tarihi AS sonGecerlilik,
            u.ilan_id AS verenIlanId,v.ilan_id AS isteyenIlanId,i.baslik AS verenBaslik,j.baslik AS isteyenBaslik,
            s.id AS islemId,s.durum AS islemDurumu,
            (SELECT COUNT(*) FROM takas_teslimatlari d JOIN teslimat_onaylari o ON o.dogrulama_id=d.dogrulama_id WHERE d.takas_islem_id=s.id AND o.kullanici_id=? AND o.onay_durumu='ONAYLANDI') AS benimOnayim
        FROM takas_teklifleri t JOIN takas_teklif_urunleri u ON u.takas_teklif_id=t.id AND u.taraf='TEKLIF_EDEN'
        JOIN takas_teklif_urunleri v ON v.takas_teklif_id=t.id AND v.taraf='TEKLIF_ALAN'
        JOIN ilanlar i ON i.id=u.ilan_id JOIN ilanlar j ON j.id=v.ilan_id
        LEFT JOIN takas_islemleri s ON s.takas_teklif_id=t.id
        WHERE t.teklif_eden_id=? OR t.teklif_alan_id=? ORDER BY t.id DESC LIMIT 100
        """,uid,uid,uid);}
    @Transactional
    public long olustur(int uid,int veren,int isteyen,String mesaj){
        if(mesaj!=null&&mesaj.length()>500)throw hata(HttpStatus.BAD_REQUEST,"Mesaj cok uzun.");
        var m=ilanlar(veren,isteyen);Ilan a=m.get(veren),b=m.get(isteyen);rol(a.sahip()==uid&&b.sahip()!=uid);uygun(a);uygun(b);uygunHesaplar(uid,b.sahip());
        kontrol(jdbc.queryForObject("""
            SELECT COUNT(*) FROM takas_teklifleri t JOIN takas_teklif_urunleri x ON x.takas_teklif_id=t.id JOIN takas_teklif_urunleri y ON y.takas_teklif_id=t.id
            WHERE t.teklif_eden_id=? AND t.teklif_alan_id=? AND t.durum='BEKLIYOR' AND t.son_gecerlilik_tarihi>NOW() AND x.ilan_id=? AND y.ilan_id=?
            """,Integer.class,uid,b.sahip(),veren,isteyen)==0,"Bu teklif zaten bekliyor.");
        long id=ekle("INSERT INTO takas_teklifleri(teklif_eden_id,teklif_alan_id,mesaj,son_gecerlilik_tarihi) VALUES (?,?,?,DATE_ADD(NOW(),INTERVAL 3 DAY))",uid,b.sahip(),mesaj);
        jdbc.update("INSERT INTO takas_teklif_urunleri(takas_teklif_id,ilan_id,taraf,tahmini_deger) VALUES (?,?,'TEKLIF_EDEN',?),(?,?,'TEKLIF_ALAN',?)",id,veren,a.deger(),id,isteyen,b.deger());return id;
    }
    @Transactional
    public long kabul(int uid,long id){
        Teklif t=teklif(id,false);taraf(t,uid);rol(t.alan()==uid);
        var urunler=jdbc.queryForList("SELECT ilan_id FROM takas_teklif_urunleri WHERE takas_teklif_id=? ORDER BY ilan_id",Integer.class,id);
        kontrol(urunler.size()==2,"Yalnizca bire bir takas destekleniyor.");
        var m=ilanlar(urunler.get(0),urunler.get(1));t=teklif(id,true);taraf(t,uid);rol(t.alan()==uid);
        uygunHesaplar(t.eden(),t.alan());kontrol(t.durum().equals("BEKLIYOR"),"Teklif beklemede degil.");
        for(Ilan i:m.values()){uygun(i);kontrol(i.sahip()==t.eden()||i.sahip()==t.alan(),"Ilan sahibi degisti.");}
        kontrol(m.get(urunler.get(0)).sahip()!=m.get(urunler.get(1)).sahip(),"Ilan sahipleri ayni.");
        kontrol(jdbc.update("UPDATE takas_teklifleri SET durum='KABUL_EDILDI',kabul_tarihi=NOW() WHERE id=? AND durum='BEKLIYOR' AND son_gecerlilik_tarihi>NOW() AND para_farki=0",id)==1,"Teklif suresi doldu veya para farki var.");
        long no=ekle("INSERT INTO takas_islemleri(takas_teklif_id,durum) VALUES (?,'TESLIMAT_BEKLIYOR')",id);
        for(Ilan i:m.values()){
            int yeni=i.sahip()==t.eden()?t.alan():t.eden();
            jdbc.update("INSERT INTO takas_urunleri(takas_islem_id,ilan_id,eski_sahip_id,yeni_sahip_id,urun_basligi,tahmini_deger) VALUES (?,?,?,?,?,?)",no,i.id(),i.sahip(),yeni,i.baslik(),i.deger());
            kontrol(jdbc.update("UPDATE ilanlar SET ilan_durumu='REZERVE' WHERE id=? AND ilan_durumu='AKTIF'",i.id())==1,"Ilan rezerve edilemedi.");
            long d=ekle("INSERT INTO teslimat_dogrulamalari(teslim_eden_id,teslim_alan_id,islem_turu,durum) VALUES (?,?,'TAKAS','ONAY_BEKLIYOR')",i.sahip(),yeni);
            jdbc.update("INSERT INTO takas_teslimatlari(takas_islem_id,dogrulama_id,teslimat_yonu) VALUES (?,?,?)",no,d,i.sahip()==t.eden()?"TEKLIF_EDENDEN_ALANA":"TEKLIF_ALANDAN_EDENE");
            jdbc.update("INSERT INTO teslimat_onaylari(dogrulama_id,kullanici_id) VALUES (?,?)",d,yeni);
        }return no;
    }
    @Transactional
    public void reddet(int uid,long id){Teklif t=teklif(id,true);taraf(t,uid);rol(t.alan()==uid);kontrol(jdbc.update("UPDATE takas_teklifleri SET durum='REDDEDILDI' WHERE id=? AND durum='BEKLIYOR'",id)==1,"Teklif beklemede degil.");}
    @Transactional
    public void vazgec(int uid,long id){Teklif t=teklif(id,true);taraf(t,uid);rol(t.eden()==uid);kontrol(jdbc.update("UPDATE takas_teklifleri SET durum='IPTAL_EDILDI' WHERE id=? AND durum='BEKLIYOR'",id)==1,"Teklif beklemede degil.");}
    @Transactional
    public String onay(int uid,long id){
        Islem s=islem(id);Teklif t=teklif(s.teklif(),true);taraf(t,uid);
        if(s.durum().equals("TAMAMLANDI"))return s.durum();kontrol(s.durum().equals("TESLIMAT_BEKLIYOR"),"Takas teslimatta degil.");
        uygunHesaplar(t.eden(),t.alan());
        var d=jdbc.queryForList("SELECT o.dogrulama_id FROM teslimat_onaylari o JOIN takas_teslimatlari d ON d.dogrulama_id=o.dogrulama_id WHERE d.takas_islem_id=? AND o.kullanici_id=?",Long.class,id,uid);kontrol(d.size()==1,"Teslimat bulunamadi.");
        jdbc.update("UPDATE teslimat_onaylari SET onay_durumu='ONAYLANDI',onay_tarihi=COALESCE(onay_tarihi,NOW()) WHERE dogrulama_id=? AND kullanici_id=?",d.getFirst(),uid);
        jdbc.update("UPDATE teslimat_dogrulamalari SET durum='TAMAMLANDI',tamamlanma_tarihi=COALESCE(tamamlanma_tarihi,NOW()) WHERE id=?",d.getFirst());
        if(jdbc.queryForObject("SELECT COUNT(*) FROM takas_teslimatlari d JOIN teslimat_onaylari o ON o.dogrulama_id=d.dogrulama_id WHERE d.takas_islem_id=? AND o.onay_durumu='ONAYLANDI'",Integer.class,id)!=2)return s.durum();
        var urunler=jdbc.queryForList("SELECT id,ilan_id,eski_sahip_id,yeni_sahip_id FROM takas_urunleri WHERE takas_islem_id=? ORDER BY ilan_id",id);
        kontrol(urunler.size()==2,"Takas urunleri eksik.");
        for(var u:urunler){int ilanId=((Number)u.get("ilan_id")).intValue(),eski=((Number)u.get("eski_sahip_id")).intValue(),yeni=((Number)u.get("yeni_sahip_id")).intValue();
            kontrol(jdbc.update("UPDATE ilanlar SET ilan_durumu='TAKAS_EDILDI' WHERE id=? AND kullanici_id=? AND ilan_durumu='REZERVE'",ilanId,eski)==1,"Rezervasyon bulunamadi.");
            long yeniId=ekle("""
                INSERT INTO ilanlar(kullanici_id,alt_kategori_id,marka_id,baslik,aciklama,cinsiyet,beden,urun_durumu,kusur_aciklamasi,ilan_durumu)
                SELECT ?,alt_kategori_id,marka_id,baslik,aciklama,cinsiyet,beden,urun_durumu,kusur_aciklamasi,'TASLAK' FROM ilanlar WHERE id=?
                """,yeni,ilanId);
            jdbc.update("INSERT INTO urun_sahipligi_gecmisi(takas_urun_id,eski_ilan_id,yeni_ilan_id,eski_sahip_id,yeni_sahip_id) VALUES (?,?,?,?,?)",u.get("id"),ilanId,yeniId,eski,yeni);
        }
        jdbc.update("UPDATE takas_islemleri SET durum='TAMAMLANDI',tamamlanma_tarihi=NOW() WHERE id=?",id);return "TAMAMLANDI";
    }
}
