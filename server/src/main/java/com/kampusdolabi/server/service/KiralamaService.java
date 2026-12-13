package com.kampusdolabi.server.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import java.sql.Statement;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static com.kampusdolabi.server.service.CuzdanService.hata;

@Service
public class KiralamaService {
    private final JdbcTemplate jdbc;
    private final CuzdanService cuzdan;
    public KiralamaService(JdbcTemplate jdbc,CuzdanService cuzdan){this.jdbc=jdbc;this.cuzdan=cuzdan;}
    public record Talep(long id,int ilanId,int kiralayanId,int sahipId,LocalDate baslangic,LocalDate bitis,BigDecimal tutar,BigDecimal depozito,String durum){}
    public record Islem(long id,long talepId,String durum){}
    public record Kod(String kod,int gecerlilikDakika){}
    private record Ilan(int sahip,String durum,boolean gizli,boolean aktif,BigDecimal ucret,BigDecimal depozito,int min,int max){}
    private record Odeme(long id,BigDecimal tutar,String tur){}
    private long ekle(String sql,Object... args){
        var key=new GeneratedKeyHolder();
        jdbc.update(c->{var p=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS);for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);return p;},key);
        return Objects.requireNonNull(key.getKey()).longValue();
    }
    private void kontrol(boolean kosul,String mesaj){if(!kosul)throw hata(HttpStatus.CONFLICT,mesaj);}
    private void taraf(Talep t,int id){if(id!=t.kiralayanId()&&id!=t.sahipId())throw hata(HttpStatus.NOT_FOUND,"Kiralama bulunamadi.");}
    private void rol(boolean kosul){if(!kosul)throw hata(HttpStatus.FORBIDDEN,"Bu islem icin yetkiniz yok.");}
    private Ilan ilan(int id){
        var r=jdbc.query("""
           SELECT i.kullanici_id,i.ilan_durumu,i.admin_gizlendi,k.aktif,k.gunluk_ucret,k.depozito,k.minimum_gun,k.maksimum_gun
           FROM ilanlar i JOIN ilan_kiralama k ON k.ilan_id=i.id WHERE i.id=? FOR UPDATE
           """,(rs,n)->new Ilan(rs.getInt(1),rs.getString(2),rs.getBoolean(3),rs.getBoolean(4),rs.getBigDecimal(5),rs.getBigDecimal(6),rs.getInt(7),rs.getInt(8)),id);
        if(r.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Kiralik ilan bulunamadi.");return r.getFirst();
    }
    private Talep talep(long id,boolean kilit){
        var r=jdbc.query("SELECT id,ilan_id,kiralayan_id,kiraya_veren_id,baslangic_tarihi,bitis_tarihi,kiralama_tutari,depozito,durum FROM kiralama_talepleri WHERE id=?"+(kilit?" FOR UPDATE":""),
           (rs,n)->new Talep(rs.getLong(1),rs.getInt(2),rs.getInt(3),rs.getInt(4),rs.getDate(5).toLocalDate(),rs.getDate(6).toLocalDate(),rs.getBigDecimal(7),rs.getBigDecimal(8),rs.getString(9)),id);
        if(r.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Talep bulunamadi.");return r.getFirst();
    }
    private Islem islem(long id,boolean kilit){
        var r=jdbc.query("SELECT id,kiralama_talep_id,durum FROM kiralama_islemleri WHERE id=?"+(kilit?" FOR UPDATE":""),(rs,n)->new Islem(rs.getLong(1),rs.getLong(2),rs.getString(3)),id);
        if(r.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Kiralama bulunamadi.");return r.getFirst();
    }
    private void hesaplar(int a,int b){cuzdan.hesapKontrol(Math.min(a,b));cuzdan.hesapKontrol(Math.max(a,b));}
    private Map<Integer,CuzdanService.Cuzdan> cuzdanlar(Talep t){int a=Math.min(t.kiralayanId(),t.sahipId()),b=Math.max(t.kiralayanId(),t.sahipId());return Map.of(a,cuzdan.kilitle(a),b,cuzdan.kilitle(b));}
    private void uygun(Ilan i,int a){
        if(i.gizli())throw hata(HttpStatus.NOT_FOUND,"Kiralik ilan bulunamadi.");
        if(i.sahip()==a)throw hata(HttpStatus.BAD_REQUEST,"Kendi ilanini kiralayamazsin.");
        kontrol(i.aktif()&&i.durum().equals("AKTIF"),"Ilan kiralamaya uygun degil.");
        hesaplar(a,i.sahip());
        int n=jdbc.queryForObject("SELECT COUNT(*) FROM kullanici_engelleri WHERE (engelleyen_id=? AND engellenen_id=?) OR (engelleyen_id=? AND engellenen_id=?)",Integer.class,a,i.sahip(),i.sahip(),a);
        rol(n==0);
    }
    private LocalDate bugun(){return jdbc.queryForObject("SELECT CURRENT_DATE",java.sql.Date.class).toLocalDate();}
    private void rezervasyonKontrol(int ilanId,LocalDate bas,LocalDate bit){
        var r=jdbc.queryForList("""
            SELECT id FROM kiralama_rezervasyonlari WHERE ilan_id=? AND durum IN ('GECICI','ONAYLANDI','AKTIF','TAMAMLANDI')
            AND baslangic_tarihi<=? AND temizlik_bitis_tarihi>=? FOR UPDATE
            """,Long.class,ilanId,bit.plusDays(1),bas);
        kontrol(r.isEmpty(),"Secilen tarihler rezervasyon veya temizlik araligiyla cakisiyor.");
    }
    @Transactional
    public Talep talepOlustur(int id,int ilanId,LocalDate bas,LocalDate bit,String mesaj){
        if(bas==null||bit==null||bas.isBefore(bugun())||bit.isBefore(bas)||ChronoUnit.DAYS.between(bas,bit)>29||bas.isAfter(bugun().plusYears(1))||(mesaj!=null&&mesaj.length()>500))throw hata(HttpStatus.BAD_REQUEST,"Gecersiz tarih veya mesaj.");
        Ilan i=ilan(ilanId);uygun(i,id);int gun=(int)ChronoUnit.DAYS.between(bas,bit)+1;
        if(gun<i.min()||gun>i.max())throw hata(HttpStatus.BAD_REQUEST,"Kiralama gun sinirina uymuyor.");
        rezervasyonKontrol(ilanId,bas,bit);
        long no=ekle("""
           INSERT INTO kiralama_talepleri(ilan_id,kiralayan_id,kiraya_veren_id,baslangic_tarihi,bitis_tarihi,gun_sayisi,gunluk_ucret,kiralama_tutari,depozito,mesaj,son_gecerlilik_tarihi)
           VALUES (?,?,?,?,?,?,?,?,?,?,DATE_ADD(NOW(),INTERVAL 24 HOUR))
           """,ilanId,id,i.sahip(),bas,bit,gun,i.ucret(),i.ucret().multiply(BigDecimal.valueOf(gun)),i.depozito(),mesaj);
        return talep(no,false);
    }
    @Transactional
    public Islem kabul(int id,long no){
        Talep t=talep(no,false);taraf(t,id);rol(id==t.sahipId());Ilan i=ilan(t.ilanId());t=talep(no,true);
        uygun(i,t.kiralayanId());kontrol(i.sahip()==t.sahipId(),"Ilan sahibi degisti.");
        kontrol(t.durum().equals("BEKLIYOR")&&!t.baslangic().isBefore(bugun()),"Talep kabul edilemez.");
        kontrol(jdbc.update("UPDATE kiralama_talepleri SET durum='KABUL_EDILDI',kabul_tarihi=NOW(),odeme_son_tarihi=DATE_ADD(NOW(),INTERVAL 30 MINUTE) WHERE id=? AND son_gecerlilik_tarihi>NOW()",no)==1,"Talep suresi doldu.");
        long n=ekle("INSERT INTO kiralama_islemleri(kiralama_talep_id,guncel_bitis_tarihi,toplam_kiralama_tutari,depozito,planlanan_iade_tarihi) VALUES (?,?,?,?,?)",no,t.bitis(),t.tutar(),t.depozito(),t.bitis().atTime(23,59));
        return islem(n,false);
    }
    @Transactional
    public Talep reddet(int id,long no){Talep t=talep(no,true);taraf(t,id);rol(t.sahipId()==id);cuzdan.hesapKontrol(id);kontrol(t.durum().equals("BEKLIYOR"),"Talep beklemede degil.");jdbc.update("UPDATE kiralama_talepleri SET durum='REDDEDILDI' WHERE id=?",no);return talep(no,false);}
    private CuzdanService.Cuzdan bloke(Talep t,long no,CuzdanService.Cuzdan c,BigDecimal tutar,String tur,String alt){
        String key="kiralama:"+no+":"+tur;
        long odeme=ekle("INSERT INTO guvenceli_odemeler(odeyen_id,alici_id,odeme_turu,tutar,durum,islem_anahtari) VALUES (?,?,?,?,'BLOKE',?)",t.kiralayanId(),t.sahipId(),tur,tutar,key);
        jdbc.update("INSERT INTO kiralama_odemeleri(kiralama_islem_id,guvenceli_odeme_id,odeme_turu) VALUES (?,?,?)",no,odeme,alt);
        return cuzdan.degistir(c,c.bakiye().subtract(tutar),c.blokeBakiye().add(tutar),tur.equals("DEPOZITO")?"DEPOZITO_BLOKE":"ODEME_BLOKE",tutar,key+":bloke",odeme,"Kiralama bloke");
    }
    @Transactional
    public Islem ode(int id,long no){
        Islem s=islem(no,false);Talep t=talep(s.talepId(),false);taraf(t,id);rol(id==t.kiralayanId());Ilan i=ilan(t.ilanId());s=islem(no,true);t=talep(s.talepId(),true);
        uygun(i,id);kontrol(i.sahip()==t.sahipId(),"Ilan sahibi degisti.");kontrol(s.durum().equals("ODEME_BEKLIYOR")&&t.durum().equals("KABUL_EDILDI")&&!t.baslangic().isBefore(bugun()),"Odeme yapilamaz.");
        kontrol(jdbc.update("UPDATE kiralama_talepleri SET durum='ODENDI' WHERE id=? AND odeme_son_tarihi>NOW()",t.id())==1,"Odeme suresi doldu.");
        rezervasyonKontrol(t.ilanId(),t.baslangic(),t.bitis());var c=cuzdanlar(t).get(id);kontrol(c.borc().signum()==0&&c.bakiye().compareTo(t.tutar().add(t.depozito()))>=0,"Yetersiz bakiye veya borc.");
        c=bloke(t,no,c,t.tutar(),"KIRALAMA","KIRALAMA_UCRETI");bloke(t,no,c,t.depozito(),"DEPOZITO","DEPOZITO");
        jdbc.update("INSERT INTO kiralama_rezervasyonlari(kiralama_islem_id,ilan_id,baslangic_tarihi,bitis_tarihi,temizlik_bitis_tarihi,durum) VALUES (?,?,?,?,?,'ONAYLANDI')",no,t.ilanId(),t.baslangic(),t.bitis(),t.bitis().plusDays(1));
        jdbc.update("UPDATE ilanlar SET ilan_durumu='REZERVE' WHERE id=?",t.ilanId());
        jdbc.update("UPDATE kiralama_islemleri SET durum='TESLIMAT_BEKLIYOR',odeme_tarihi=NOW() WHERE id=?",no);return islem(no,false);
    }
    private void asama(Islem s,Talep t,String tur){
        if(!"TESLIM".equals(tur)&&!"IADE".equals(tur))throw hata(HttpStatus.BAD_REQUEST,"Gecersiz teslimat turu.");
        kontrol(s.durum().equals(tur.equals("TESLIM")?"TESLIMAT_BEKLIYOR":"KIRALAMA_AKTIF"),"Teslimat asamasi uygun degil.");
        if(tur.equals("TESLIM"))kontrol(!bugun().isBefore(t.baslangic())&&!bugun().isAfter(t.bitis()),"Teslimat tarihi uygun degil.");
    }
    private String hash(String kod){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(kod.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
    @Transactional
    public Kod kodOlustur(int id,long no,String tur){
        Islem s=islem(no,false);Talep t=talep(s.talepId(),false);taraf(t,id);ilan(t.ilanId());s=islem(no,true);asama(s,t,tur);cuzdan.hesapKontrol(id);
        int alan=tur.equals("TESLIM")?t.kiralayanId():t.sahipId(),eden=tur.equals("TESLIM")?t.sahipId():t.kiralayanId();rol(id==alan);
        var ds=jdbc.queryForList("SELECT id FROM kiralama_teslimatlari WHERE kiralama_islem_id=? AND teslimat_turu=? FOR UPDATE",Long.class,no,tur);
        long teslim,dogrulama;
        if(ds.isEmpty()){
            teslim=ekle("INSERT INTO kiralama_teslimatlari(kiralama_islem_id,teslimat_turu) VALUES (?,?)",no,tur);
            dogrulama=ekle("INSERT INTO teslimat_dogrulamalari(teslim_eden_id,teslim_alan_id,islem_turu,durum) VALUES (?,?,?,'DOGRULAMA_BEKLIYOR')",eden,alan,tur.equals("TESLIM")?"KIRALAMA_TESLIM":"KIRALAMA_IADE");
            jdbc.update("INSERT INTO kiralama_dogrulama_baglantilari(kiralama_teslimat_id,dogrulama_id) VALUES (?,?)",teslim,dogrulama);
        }else{teslim=ds.getFirst();dogrulama=jdbc.queryForObject("SELECT dogrulama_id FROM kiralama_dogrulama_baglantilari WHERE kiralama_teslimat_id=?",Long.class,teslim);}
        jdbc.update("UPDATE teslimat_kodlari SET iptal_edildi=TRUE WHERE dogrulama_id=? AND kullanildi=FALSE",dogrulama);
        String kod=UUID.randomUUID().toString();
        jdbc.update("INSERT INTO teslimat_kodlari(dogrulama_id,kod_sahibi_id,kod_hash,son_gecerlilik_tarihi) VALUES (?,?,?,DATE_ADD(NOW(),INTERVAL 10 MINUTE))",dogrulama,alan,hash(kod));
        return new Kod(kod,10);
    }
    @Transactional
    public Islem kodOnayla(int id,long no,String tur,String kod){
        Islem s=islem(no,false);Talep t=talep(s.talepId(),false);taraf(t,id);ilan(t.ilanId());s=islem(no,true);asama(s,t,tur);cuzdan.hesapKontrol(id);
        rol(id==(tur.equals("TESLIM")?t.sahipId():t.kiralayanId()));
        if(kod==null||!kod.matches("[a-fA-F0-9-]{36}"))throw hata(HttpStatus.BAD_REQUEST,"Gecersiz kod.");
        var ds=jdbc.queryForList("SELECT b.dogrulama_id FROM kiralama_teslimatlari k JOIN kiralama_dogrulama_baglantilari b ON b.kiralama_teslimat_id=k.id WHERE k.kiralama_islem_id=? AND k.teslimat_turu=? FOR UPDATE",Long.class,no,tur);
        kontrol(ds.size()==1,"Once alici kod olusturmali.");long d=ds.getFirst();
        kontrol(jdbc.update("UPDATE teslimat_kodlari SET kullanildi=TRUE,dogrulama_tarihi=NOW() WHERE dogrulama_id=? AND kod_hash=? AND kullanildi=FALSE AND iptal_edildi=FALSE AND son_gecerlilik_tarihi>NOW()",d,hash(kod))==1,"Kod hatali veya suresi dolmus.");
        jdbc.update("UPDATE teslimat_dogrulamalari SET durum='TAMAMLANDI',tamamlanma_tarihi=NOW() WHERE id=?",d);
        jdbc.update("UPDATE kiralama_teslimatlari SET kiralayan_onay=TRUE,kiraya_veren_onay=TRUE,kiralayan_onay_tarihi=NOW(),kiraya_veren_onay_tarihi=NOW(),kod_dogrulandi=TRUE,durum='TAMAMLANDI',tamamlanma_tarihi=NOW(),urun_durumu='HASARSIZ' WHERE kiralama_islem_id=? AND teslimat_turu=?",no,tur);
        if(tur.equals("TESLIM")){
            kontrol(jdbc.update("UPDATE ilanlar SET ilan_durumu='KIRALANDI' WHERE id=? AND ilan_durumu='REZERVE'",t.ilanId())==1,"Ilan rezervasyonu bulunamadi.");
            jdbc.update("UPDATE kiralama_rezervasyonlari SET durum='AKTIF' WHERE kiralama_islem_id=?",no);
            jdbc.update("UPDATE kiralama_islemleri SET durum='KIRALAMA_AKTIF',teslimat_tarihi=NOW() WHERE id=?",no);
        }else{
            sonuclandir(t,no,false);
            kontrol(jdbc.update("UPDATE ilanlar SET ilan_durumu='AKTIF' WHERE id=? AND ilan_durumu='KIRALANDI'",t.ilanId())==1,"Kiralik ilan bulunamadi.");
            jdbc.update("UPDATE kiralama_rezervasyonlari SET durum='TAMAMLANDI' WHERE kiralama_islem_id=?",no);
            jdbc.update("UPDATE kiralama_islemleri SET durum='TAMAMLANDI',gercek_iade_tarihi=NOW(),tamamlanma_tarihi=NOW() WHERE id=?",no);
        }
        return islem(no,false);
    }
    private void sonuclandir(Talep t,long no,boolean iptal){
        var odemeler=jdbc.query("SELECT g.id,g.tutar,g.odeme_turu FROM kiralama_odemeleri k JOIN guvenceli_odemeler g ON g.id=k.guvenceli_odeme_id WHERE k.kiralama_islem_id=? AND g.durum='BLOKE' ORDER BY g.id FOR UPDATE",(rs,n)->new Odeme(rs.getLong(1),rs.getBigDecimal(2),rs.getString(3)),no);
        kontrol(odemeler.size()==2,"Bloke odemeler bulunamadi.");var c=cuzdanlar(t);var a=c.get(t.kiralayanId());var b=c.get(t.sahipId());
        for(var o:odemeler){boolean iade=iptal||o.tur().equals("DEPOZITO");String key="kiralama:"+no+":"+o.tur();
            a=cuzdan.degistir(a,iade?a.bakiye().add(o.tutar()):a.bakiye(),a.blokeBakiye().subtract(o.tutar()),iade?(o.tur().equals("DEPOZITO")?"DEPOZITO_IADE":"IADE"):"ODEME_AKTARIMI",o.tutar(),key+":sonuc",o.id(),"Kiralama odeme sonucu");
            if(!iade)b=cuzdan.degistir(b,b.bakiye().add(o.tutar()),b.blokeBakiye(),"KIRALAMA_ODEMESI",o.tutar(),key+":gelir",o.id(),"Kiralama geliri");
            jdbc.update("UPDATE guvenceli_odemeler SET durum=?,sonuclanma_tarihi=NOW() WHERE id=?",iade?"IADE_EDILDI":"AKTARILDI",o.id());
        }
    }
    @Transactional
    public Islem iptal(int id,long no){
        Islem s=islem(no,false);Talep t=talep(s.talepId(),false);taraf(t,id);ilan(t.ilanId());s=islem(no,true);cuzdan.hesapKontrol(id);
        kontrol(s.durum().equals("ODEME_BEKLIYOR")||s.durum().equals("TESLIMAT_BEKLIYOR"),"Teslim sonrasi iptal edilemez.");
        if(s.durum().equals("TESLIMAT_BEKLIYOR")){
            sonuclandir(t,no,true);
            kontrol(jdbc.update("UPDATE ilanlar SET ilan_durumu='AKTIF' WHERE id=? AND ilan_durumu='REZERVE'",t.ilanId())==1,"Rezervasyon bulunamadi.");
            jdbc.update("UPDATE kiralama_rezervasyonlari SET durum='IPTAL_EDILDI' WHERE kiralama_islem_id=?",no);
            jdbc.update("UPDATE teslimat_kodlari k JOIN kiralama_dogrulama_baglantilari b ON b.dogrulama_id=k.dogrulama_id JOIN kiralama_teslimatlari d ON d.id=b.kiralama_teslimat_id SET k.iptal_edildi=TRUE WHERE d.kiralama_islem_id=? AND k.kullanildi=FALSE",no);
            jdbc.update("UPDATE teslimat_dogrulamalari k JOIN kiralama_dogrulama_baglantilari b ON b.dogrulama_id=k.id JOIN kiralama_teslimatlari d ON d.id=b.kiralama_teslimat_id SET k.durum='IPTAL_EDILDI' WHERE d.kiralama_islem_id=?",no);
        }
        jdbc.update("UPDATE kiralama_talepleri SET durum='IPTAL_EDILDI' WHERE id=?",t.id());
        jdbc.update("UPDATE kiralama_islemleri SET durum='IPTAL_EDILDI',iptal_tarihi=NOW(),iptal_nedeni='Taraf iptali' WHERE id=?",no);return islem(no,false);
    }
    @Transactional(readOnly=true)
    public List<Map<String,Object>> liste(int id){return jdbc.queryForList("""
      SELECT t.id AS talep_id,t.ilan_id,i.baslik,t.kiralayan_id,t.kiraya_veren_id,t.baslangic_tarihi,t.bitis_tarihi,t.kiralama_tutari,t.depozito,t.durum AS talep_durumu,s.id AS islem_id,s.durum AS islem_durumu
      FROM kiralama_talepleri t JOIN ilanlar i ON i.id=t.ilan_id LEFT JOIN kiralama_islemleri s ON s.kiralama_talep_id=t.id WHERE t.kiralayan_id=? OR t.kiraya_veren_id=? ORDER BY t.id DESC LIMIT 100
      """,id,id);}
}
