package com.kampusdolabi.server;
import com.kampusdolabi.server.service.SikayetService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
@Transactional
class SikayetIntegrationTests {
    @Autowired JdbcTemplate jdbc;
    @Autowired SikayetService service;
    private int user(String rol){String ad="b10_"+UUID.randomUUID().toString().replace("-","").substring(0,12);assertEquals(1,jdbc.update("INSERT INTO kullanicilar(ad,soyad,kullanici_adi,email,sifre_hash,rol_id,email_dogrulandi,hesap_durumu) SELECT 'Test','Sikayet',?,?,'!TEST_ONLY_NO_LOGIN!',id,TRUE,'AKTIF' FROM roller WHERE rol_adi=?",ad,ad+"@ogrenci.ibu.edu.tr",rol));return jdbc.queryForObject("SELECT id FROM kullanicilar WHERE kullanici_adi=?",Integer.class,ad);}
    private long olustur(int a,int b){return service.olustur(a,b,null,"DIGER","Test sikayeti");}
    private String durum(long id){return jdbc.queryForObject("SELECT durum FROM sikayetler WHERE id=?",String.class,id);}
    private long karar(int admin,long id){service.incele(admin,"ADMIN",id);return service.kararVer(admin,"ADMIN",id,"REDDEDILDI","Test karari");}
    @Test void tamAkis(){int a=user("STUDENT"),b=user("STUDENT"),m=user("ADMIN"),n=user("SUPER_ADMIN");long id=olustur(a,b);assertEquals("BEKLIYOR",durum(id));karar(m,id);assertEquals("REDDEDILDI",durum(id));long it=service.itirazEt(a,id,"Test itiraz");assertEquals("ITIRAZ_EDILDI",durum(id));service.itirazKarar(n,"SUPER_ADMIN",it,"KARAR_DEGISTIRILDI","KABUL_EDILDI","Yeni karar");assertEquals("KAPATILDI",durum(id));assertEquals("KABUL_EDILDI",jdbc.queryForObject("SELECT yeni_karar FROM itiraz_kararlari WHERE itiraz_id=?",String.class,it));assertEquals(5,jdbc.queryForObject("SELECT COUNT(*) FROM sikayet_gecmisi WHERE sikayet_id=?",Integer.class,id));assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM admin_islem_kayitlari WHERE hedef_turu='SIKAYET' AND hedef_id=?",Integer.class,id));}
    @Test void yabanciGoremez(){int a=user("STUDENT"),b=user("STUDENT"),c=user("STUDENT");olustur(a,b);assertEquals(1,service.liste(a).size());assertEquals(1,service.liste(b).size());assertTrue(service.liste(c).isEmpty());}
    @Test void ogrenciAdminOlamaz(){int a=user("STUDENT"),b=user("STUDENT");long id=olustur(a,b);assertEquals(403,assertThrows(ResponseStatusException.class,()->service.incele(a,"ADMIN",id)).getStatusCode().value());}
    @Test void ilkAdminItirazCozemez(){int a=user("STUDENT"),b=user("STUDENT"),m=user("ADMIN");long id=olustur(a,b);karar(m,id);long it=service.itirazEt(b,id,"Test itiraz");assertEquals(403,assertThrows(ResponseStatusException.class,()->service.itirazKarar(m,"ADMIN",it,"KARAR_ONANDI",null,"Test")).getStatusCode().value());}
    @Test void suresiDolanItirazReddedilir(){int a=user("STUDENT"),b=user("STUDENT"),m=user("ADMIN");long id=olustur(a,b);long k=karar(m,id);jdbc.update("UPDATE sikayet_kararlari SET karar_tarihi=DATE_SUB(NOW(),INTERVAL 8 DAY),itiraz_son_tarihi=DATE_SUB(NOW(),INTERVAL 1 DAY) WHERE id=?",k);assertEquals(409,assertThrows(ResponseStatusException.class,()->service.itirazEt(a,id,"Gec itiraz")).getStatusCode().value());}
}
