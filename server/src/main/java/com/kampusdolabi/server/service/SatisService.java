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
public class SatisService {
    private final JdbcTemplate jdbc;
    private final CuzdanService cuzdan;
    public SatisService(JdbcTemplate jdbc,CuzdanService cuzdan){this.jdbc=jdbc;this.cuzdan=cuzdan;}
    public record Siparis(long id,int aliciId,int saticiId,BigDecimal toplamTutar,String durum) {}
    private record Ilan(int saticiId,String baslik,BigDecimal fiyat,String durum,boolean aktif,boolean gizli) {}
    private record Odeme(long id, BigDecimal tutar, String durum) {}
    private long ekle(String sql,Object... args){
        var key=new GeneratedKeyHolder();
        jdbc.update(c->{var p=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS);
            for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);return p;},key);
        return Objects.requireNonNull(key.getKey()).longValue();
    }
    private Siparis siparis(long id,boolean kilit){
        var s=jdbc.query("SELECT id,alici_id,satici_id,toplam_tutar,durum FROM satis_siparisleri WHERE id=?"+(kilit?" FOR UPDATE":""),
          (rs,n)->new Siparis(rs.getLong(1),rs.getInt(2),rs.getInt(3),rs.getBigDecimal(4),rs.getString(5)),id);
        if(s.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Siparis bulunamadi.");return s.getFirst();
    }
    private void taraf(Siparis s,int id){if(id!=s.aliciId() && id!=s.saticiId())throw hata(HttpStatus.NOT_FOUND,"Siparis bulunamadi.");}
    private void durum(Siparis s,String d){if(!d.equals(s.durum()))throw hata(HttpStatus.CONFLICT,"Siparis bu isleme uygun degil.");}
    private void engelKontrol(int a,int b){
        Integer n=jdbc.queryForObject("SELECT COUNT(*) FROM kullanici_engelleri WHERE (engelleyen_id=? AND engellenen_id=?) OR (engelleyen_id=? AND engellenen_id=?)",Integer.class,a,b,b,a);
        if(n!=null && n>0)throw hata(HttpStatus.FORBIDDEN,"Bu kullanici ile islem yapilamaz.");
    }
    private Map<Integer,CuzdanService.Cuzdan> cuzdanlar(int a,int b){
        int min=Math.min(a,b),max=Math.max(a,b);
        return Map.of(min,cuzdan.kilitle(min),max,cuzdan.kilitle(max));
    }
    @Transactional
    public Siparis satinAl(int alici,int ilanId){
        var ilanlar=jdbc.query("""
           SELECT i.kullanici_id,i.baslik,s.satis_fiyati,i.ilan_durumu,s.aktif,i.admin_gizlendi
           FROM ilanlar i JOIN ilan_satis s ON s.ilan_id=i.id WHERE i.id=? FOR UPDATE
           """,(rs,n)->new Ilan(rs.getInt(1),rs.getString(2),rs.getBigDecimal(3),rs.getString(4),rs.getBoolean(5),rs.getBoolean(6)),ilanId);
        if(ilanlar.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Satis ilani bulunamadi.");
        Ilan i=ilanlar.getFirst();int satici=i.saticiId();
        if(i.gizli())throw hata(HttpStatus.NOT_FOUND,"Satis ilani bulunamadi.");
        if(alici==satici)throw hata(HttpStatus.BAD_REQUEST,"Kendi ilanini satin alamazsin.");
        if(!i.aktif() || !"AKTIF".equals(i.durum()))throw hata(HttpStatus.CONFLICT,"Ilan satisa uygun degil.");
        cuzdan.hesapKontrol(Math.min(alici,satici));cuzdan.hesapKontrol(Math.max(alici,satici));engelKontrol(alici,satici);
        var c=cuzdanlar(alici,satici).get(alici);BigDecimal fiyat=i.fiyat();
        if(c.borc().signum()>0 || c.bakiye().compareTo(fiyat)<0)throw hata(HttpStatus.CONFLICT,"Yetersiz bakiye veya odenmemis borc.");
        long id=ekle("""
          INSERT INTO satis_siparisleri(alici_id,satici_id,toplam_tutar,durum,odeme_son_tarihi,odeme_tarihi)
          VALUES (?,?,?,'ODEME_ALINDI',DATE_ADD(NOW(),INTERVAL 30 MINUTE),NOW())
          """,alici,satici,fiyat);
        jdbc.update("INSERT INTO siparis_urunleri(siparis_id,ilan_id,urun_basligi,satis_fiyati) VALUES (?,?,?,?)",id,ilanId,i.baslik(),fiyat);
        long odeme=ekle("INSERT INTO guvenceli_odemeler(odeyen_id,alici_id,odeme_turu,tutar,durum,islem_anahtari) VALUES (?,?,'SATIS',?,'BLOKE',?)",alici,satici,fiyat,"satis:"+id);
        jdbc.update("INSERT INTO satis_odemeleri(siparis_id,guvenceli_odeme_id) VALUES (?,?)",id,odeme);
        cuzdan.degistir(c,c.bakiye().subtract(fiyat),c.blokeBakiye().add(fiyat),"ODEME_BLOKE",fiyat,"satis:"+id+":bloke",odeme,"Satis odemesi bloke");
        jdbc.update("UPDATE ilanlar SET ilan_durumu='REZERVE' WHERE id=?",ilanId);
        return siparis(id,false);
    }
    @Transactional(readOnly=true)
    public List<Map<String,Object>> liste(int id){
        return jdbc.queryForList("""
          SELECT s.id,s.alici_id,s.satici_id,s.toplam_tutar,s.durum,s.olusturma_tarihi,u.ilan_id,u.urun_basligi
          FROM satis_siparisleri s JOIN siparis_urunleri u ON u.siparis_id=s.id
          WHERE s.alici_id=? OR s.satici_id=? ORDER BY s.id DESC LIMIT 100
          """,id,id);
    }
    @Transactional
    public Siparis teslimEt(int id,long siparisId){
        Siparis s=siparis(siparisId,true);taraf(s,id);
        if(s.saticiId()!=id)throw hata(HttpStatus.FORBIDDEN,"Yalnizca satici teslim bildirebilir.");
        cuzdan.hesapKontrol(id);durum(s,"ODEME_ALINDI");
        jdbc.update("UPDATE satis_siparisleri SET durum='TESLIMAT_BEKLIYOR' WHERE id=?",siparisId);
        return siparis(siparisId,false);
    }
    private Odeme odeme(long id){
        var o=jdbc.query("""
          SELECT g.id,g.tutar,g.durum FROM satis_odemeleri so JOIN guvenceli_odemeler g ON g.id=so.guvenceli_odeme_id
          WHERE so.siparis_id=? FOR UPDATE
          """,(rs,n)->new Odeme(rs.getLong(1),rs.getBigDecimal(2),rs.getString(3)),id);
        if(o.isEmpty() || !"BLOKE".equals(o.getFirst().durum()))throw hata(HttpStatus.CONFLICT,"Bloke odeme bulunamadi.");return o.getFirst();
    }
    @Transactional
    public Siparis onayla(int id,long siparisId){
        Siparis s=siparis(siparisId,true);taraf(s,id);
        if(s.aliciId()!=id)throw hata(HttpStatus.FORBIDDEN,"Yalnizca alici teslimi onaylayabilir.");
        cuzdan.hesapKontrol(id);durum(s,"TESLIMAT_BEKLIYOR");
        Odeme o=odeme(siparisId);var c=cuzdanlar(s.aliciId(),s.saticiId());var a=c.get(s.aliciId());var b=c.get(s.saticiId());
        cuzdan.degistir(a,a.bakiye(),a.blokeBakiye().subtract(o.tutar()),"ODEME_AKTARIMI",o.tutar(),"satis:"+siparisId+":aktar",o.id(),"Satis odemesi aktarildi");
        cuzdan.degistir(b,b.bakiye().add(o.tutar()),b.blokeBakiye(),"SATIS_GELIRI",o.tutar(),"satis:"+siparisId+":gelir",o.id(),"Satis geliri");
        jdbc.update("UPDATE guvenceli_odemeler SET durum='AKTARILDI',sonuclanma_tarihi=NOW() WHERE id=?",o.id());
        if(jdbc.update("UPDATE ilanlar i JOIN siparis_urunleri u ON u.ilan_id=i.id SET i.ilan_durumu='SATILDI' WHERE u.siparis_id=? AND i.ilan_durumu='REZERVE'",siparisId)!=1)
            throw hata(HttpStatus.CONFLICT,"Ilan rezervasyonu bulunamadi.");
        jdbc.update("UPDATE satis_siparisleri SET durum='TAMAMLANDI',tamamlanma_tarihi=NOW() WHERE id=?",siparisId);
        return siparis(siparisId,false);
    }
    @Transactional
    public Siparis iptal(int id,long siparisId){
        Siparis s=siparis(siparisId,true);taraf(s,id);cuzdan.hesapKontrol(id);durum(s,"ODEME_ALINDI");
        Odeme o=odeme(siparisId);var a=cuzdan.kilitle(s.aliciId());
        cuzdan.degistir(a,a.bakiye().add(o.tutar()),a.blokeBakiye().subtract(o.tutar()),"IADE",o.tutar(),"satis:"+siparisId+":iade",o.id(),"Satis iptali iadesi");
        jdbc.update("UPDATE guvenceli_odemeler SET durum='IADE_EDILDI',sonuclanma_tarihi=NOW() WHERE id=?",o.id());
        jdbc.update("UPDATE ilanlar i JOIN siparis_urunleri u ON u.ilan_id=i.id SET i.ilan_durumu='AKTIF' WHERE u.siparis_id=? AND i.ilan_durumu='REZERVE'",siparisId);
        jdbc.update("UPDATE satis_siparisleri SET durum='IPTAL_EDILDI',iptal_tarihi=NOW(),iptal_nedeni='Taraf iptali' WHERE id=?",siparisId);
        return siparis(siparisId,false);
    }
}
