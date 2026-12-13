package com.kampusdolabi.server.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import java.sql.Statement;
import java.util.*;
import static com.kampusdolabi.server.service.CuzdanService.hata;

@Service
public class SikayetService {
    private final JdbcTemplate jdbc;
    private final CuzdanService cuzdan;
    private final AdminYetkiService yetki;
    public SikayetService(JdbcTemplate jdbc,CuzdanService cuzdan,AdminYetkiService yetki){this.jdbc=jdbc;this.cuzdan=cuzdan;this.yetki=yetki;}
    private static final Set<String> TURLER=Set.of("DOLANDIRICILIK","YANILTICI_ILAN","UYGUNSUZ_ICERIK","HAKARET_TACIZ","BULUSMAYA_GELMEME","GIZLI_KUSUR","URUN_HASARI","GEC_IADE","IADE_ETMEME","ODEME_SORUNU","DIGER");
    private static final Set<String> KARARLAR=Set.of("KABUL_EDILDI","KISMEN_KABUL_EDILDI","REDDEDILDI");
    private static final Set<String> ITIRAZ_KARARLARI=Set.of("KARAR_ONANDI","KARAR_DEGISTIRILDI","KARAR_IPTAL_EDILDI");
    private record Sikayet(long id,int eden,int edilen,String durum,Integer admin){}
    private record Karar(long id,int admin,String karar,boolean sureVar){}
    private record Itiraz(long id,long sikayetId,String durum){}
    private long ekle(String sql,Object... args){var key=new GeneratedKeyHolder();jdbc.update(c->{var p=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS);for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);return p;},key);return Objects.requireNonNull(key.getKey()).longValue();}
    private String metin(String s){if(s==null||s.isBlank()||s.length()>2000)throw hata(HttpStatus.BAD_REQUEST,"Aciklama 1-2000 karakter olmali.");return s.strip();}
    private void secim(Set<String> izin,String s){if(s==null||!izin.contains(s))throw hata(HttpStatus.BAD_REQUEST,"Gecersiz secim.");}
    private void admin(int id,String rol,String kod){if(!yetki.yetkiKodlariniGetir(id,rol).contains(kod))throw hata(HttpStatus.FORBIDDEN,"Admin yetkisi gerekli.");}
    private void ogrenci(int id){Integer n=jdbc.queryForObject("SELECT COUNT(*) FROM kullanicilar k JOIN roller r ON r.id=k.rol_id WHERE k.id=? AND r.rol_adi='STUDENT' AND k.email_dogrulandi=TRUE AND k.hesap_durumu IN ('AKTIF','KISITLI')",Integer.class,id);if(n==null||n!=1)throw hata(HttpStatus.FORBIDDEN,"Dogrulanmis ogrenci gerekli.");}
    private Sikayet sikayet(long id){var l=jdbc.query("SELECT id,sikayet_eden_id,sikayet_edilen_id,durum,atanan_admin_id FROM sikayetler WHERE id=? FOR UPDATE",(r,n)->new Sikayet(r.getLong(1),r.getInt(2),r.getInt(3),r.getString(4),r.getObject(5,Integer.class)),id);if(l.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Sikayet bulunamadi.");return l.getFirst();}
    private void taraf(Sikayet s,int id){if(s.eden()!=id&&s.edilen()!=id)throw hata(HttpStatus.NOT_FOUND,"Sikayet bulunamadi.");}
    private Karar karar(long id){var l=jdbc.query("SELECT id,karar_veren_admin_id,karar,itiraz_son_tarihi>=NOW() FROM sikayet_kararlari WHERE sikayet_id=?",(r,n)->new Karar(r.getLong(1),r.getInt(2),r.getString(3),r.getBoolean(4)),id);if(l.isEmpty())throw hata(HttpStatus.CONFLICT,"Karar bulunamadi.");return l.getFirst();}
    private void gecmis(long id,int actor,String tur,String once,String sonra,String aciklama){jdbc.update("INSERT INTO sikayet_gecmisi(sikayet_id,islem_yapan_id,islem_turu,onceki_durum,sonraki_durum,aciklama) VALUES (?,?,?,?,?,?)",id,actor,tur,once,sonra,aciklama.substring(0,Math.min(1000,aciklama.length())));}
    private void audit(int admin,long id,String hedef,String tur,String once,String sonra,String aciklama){jdbc.update("INSERT INTO admin_islem_kayitlari(admin_id,islem_turu,hedef_turu,hedef_id,onceki_deger,sonraki_deger,aciklama) VALUES (?,?,?,?,JSON_OBJECT('durum',?),JSON_OBJECT('durum',?),?)",admin,tur,hedef,id,once,sonra,aciklama);}
    @Transactional
    public long olustur(int id,int hedef,Integer ilanId,String tur,String aciklama){
        secim(TURLER,tur);String a=metin(aciklama);if(id==hedef)throw hata(HttpStatus.BAD_REQUEST,"Kendini sikayet edemezsin.");cuzdan.hesapKontrol(id);
        Integer n=jdbc.queryForObject("SELECT COUNT(*) FROM kullanicilar k JOIN roller r ON r.id=k.rol_id WHERE k.id=? AND r.rol_adi='STUDENT'",Integer.class,hedef);if(n==null||n!=1)throw hata(HttpStatus.NOT_FOUND,"Ogrenci bulunamadi.");
        if(ilanId!=null){Integer m=jdbc.queryForObject("SELECT COUNT(*) FROM ilanlar WHERE id=? AND kullanici_id=?",Integer.class,ilanId,hedef);if(m==null||m!=1)throw hata(HttpStatus.BAD_REQUEST,"Ilan hedef kullaniciya ait degil.");}
        long no=ekle("INSERT INTO sikayetler(sikayet_eden_id,sikayet_edilen_id,ilan_id,sikayet_turu,aciklama) VALUES (?,?,?,?,?)",id,hedef,ilanId,tur,a);gecmis(no,id,"SIKAYET_OLUSTURULDU",null,"BEKLIYOR","Sikayet olusturuldu.");return no;
    }
    private static final String LISTE="""
        SELECT s.id,s.sikayet_eden_id,s.sikayet_edilen_id,s.ilan_id,s.sikayet_turu,s.aciklama,s.durum,s.atanan_admin_id,s.olusturma_tarihi,
          k.id AS karar_id,k.karar,k.karar_aciklamasi,k.itiraz_son_tarihi,
          i.id AS itiraz_id,i.durum AS itiraz_durumu,i.itiraz_aciklamasi,
          ik.karar AS itiraz_karari,ik.yeni_karar,ik.karar_aciklamasi AS itiraz_karar_aciklamasi
        FROM sikayetler s LEFT JOIN sikayet_kararlari k ON k.sikayet_id=s.id
        LEFT JOIN sikayet_itirazlari i ON i.sikayet_karar_id=k.id LEFT JOIN itiraz_kararlari ik ON ik.itiraz_id=i.id
        """;
    @Transactional(readOnly=true)
    public List<Map<String,Object>> liste(int id){ogrenci(id);return jdbc.queryForList(LISTE+" WHERE s.sikayet_eden_id=? OR s.sikayet_edilen_id=? ORDER BY s.id DESC LIMIT 100",id,id);}
    @Transactional(readOnly=true)
    public List<Map<String,Object>> adminListe(int id,String rol){admin(id,rol,"SIKAYET_YONET");return jdbc.queryForList(LISTE+" ORDER BY s.id DESC LIMIT 100");}
    @Transactional(readOnly=true)
    public List<Map<String,Object>> itirazListe(int id,String rol){admin(id,rol,"ITIRAZ_YONET");return jdbc.queryForList(LISTE+" WHERE i.id IS NOT NULL ORDER BY i.id DESC LIMIT 100");}
    @Transactional
    public void incele(int id,String rol,long no){admin(id,rol,"SIKAYET_YONET");var s=sikayet(no);if(!"BEKLIYOR".equals(s.durum()))throw hata(HttpStatus.CONFLICT,"Sikayet beklemede degil.");jdbc.update("UPDATE sikayetler SET durum='INCELENIYOR',atanan_admin_id=?,inceleme_baslangic_tarihi=NOW() WHERE id=?",id,no);gecmis(no,id,"INCELEME_BASLADI",s.durum(),"INCELENIYOR","Inceleme basladi.");audit(id,no,"SIKAYET","SIKAYET_INCELEME",s.durum(),"INCELENIYOR","Inceleme basladi.");}
    @Transactional
    public long kararVer(int id,String rol,long no,String sonuc,String aciklama){admin(id,rol,"SIKAYET_YONET");secim(KARARLAR,sonuc);String a=metin(aciklama);var s=sikayet(no);if(!"INCELENIYOR".equals(s.durum())||!Objects.equals(s.admin(),id))throw hata(HttpStatus.CONFLICT,"Atanan admin incelemeyi tamamlamali.");
        long k=ekle("INSERT INTO sikayet_kararlari(sikayet_id,karar_veren_admin_id,karar,karar_aciklamasi,karar_tarihi,itiraz_son_tarihi) VALUES (?,?,?,?,NOW(),DATE_ADD(NOW(),INTERVAL 7 DAY))",no,id,sonuc,a);
        String d="REDDEDILDI".equals(sonuc)?"REDDEDILDI":"KARARA_BAGLANDI";jdbc.update("UPDATE sikayetler SET durum=? WHERE id=?",d,no);gecmis(no,id,"KARAR_VERILDI",s.durum(),d,a);audit(id,no,"SIKAYET","SIKAYET_KARARI",s.durum(),sonuc,a);return k;
    }
    @Transactional
    public long itirazEt(int id,long no,String aciklama){ogrenci(id);String a=metin(aciklama);var s=sikayet(no);taraf(s,id);if(!Set.of("KARARA_BAGLANDI","REDDEDILDI").contains(s.durum()))throw hata(HttpStatus.CONFLICT,"Itiraza uygun karar yok.");var k=karar(no);if(!k.sureVar())throw hata(HttpStatus.CONFLICT,"Itiraz suresi doldu.");
        long i=ekle("INSERT INTO sikayet_itirazlari(sikayet_karar_id,itiraz_eden_id,itiraz_aciklamasi) VALUES (?,?,?)",k.id(),id,a);jdbc.update("UPDATE sikayetler SET durum='ITIRAZ_EDILDI' WHERE id=?",no);gecmis(no,id,"ITIRAZ_OLUSTURULDU",s.durum(),"ITIRAZ_EDILDI",a);return i;
    }
    @Transactional
    public long itirazKarar(int id,String rol,long itirazId,String sonuc,String yeniKarar,String aciklama){admin(id,rol,"ITIRAZ_YONET");secim(ITIRAZ_KARARLARI,sonuc);String a=metin(aciklama);if("KARAR_DEGISTIRILDI".equals(sonuc))secim(KARARLAR,yeniKarar);else if(yeniKarar!=null)throw hata(HttpStatus.BAD_REQUEST,"Yeni karar yalnizca karar degisikliginde girilir.");
        var l=jdbc.query("SELECT k.sikayet_id FROM sikayet_itirazlari i JOIN sikayet_kararlari k ON k.id=i.sikayet_karar_id WHERE i.id=?",(r,n)->r.getLong(1),itirazId);if(l.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Itiraz bulunamadi.");long no=l.getFirst();var s=sikayet(no);var k=karar(no);if(k.admin()==id)throw hata(HttpStatus.FORBIDDEN,"Ilk karari veren admin itirazi sonuclandiramaz.");if(!"ITIRAZ_EDILDI".equals(s.durum()))throw hata(HttpStatus.CONFLICT,"Itiraz beklemede degil.");
        if(jdbc.update("UPDATE sikayet_itirazlari SET durum='SONUCLANDI',atanan_admin_id=?,inceleme_tarihi=NOW(),sonuclanma_tarihi=NOW() WHERE id=? AND durum='BEKLIYOR'",id,itirazId)!=1)throw hata(HttpStatus.CONFLICT,"Itiraz beklemede degil.");
        long kid=ekle("INSERT INTO itiraz_kararlari(itiraz_id,karar_veren_admin_id,karar,yeni_karar,karar_aciklamasi) VALUES (?,?,?,?,?)",itirazId,id,sonuc,yeniKarar,a);jdbc.update("UPDATE sikayetler SET durum='KAPATILDI',kapanma_tarihi=NOW() WHERE id=?",no);gecmis(no,id,"ITIRAZ_SONUCLANDI",s.durum(),"KAPATILDI",a);audit(id,itirazId,"ITIRAZ","ITIRAZ_KARARI","BEKLIYOR",sonuc,a);return kid;
    }
}
