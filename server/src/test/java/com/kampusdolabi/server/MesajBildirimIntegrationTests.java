package com.kampusdolabi.server;

import com.kampusdolabi.server.service.MesajService;
import com.kampusdolabi.server.service.BildirimService;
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
class MesajBildirimIntegrationTests {
    @Autowired JdbcTemplate jdbc;
    @Autowired MesajService mesaj;
    @Autowired BildirimService bildirim;
    private int ogrenci(){
        String ad="b9_"+UUID.randomUUID().toString().replace("-","").substring(0,12);
        assertEquals(1,jdbc.update("""
            INSERT INTO kullanicilar(ad,soyad,kullanici_adi,email,sifre_hash,rol_id,email_dogrulandi,hesap_durumu)
            SELECT 'Test','Mesaj',?,?,'!TEST_ONLY_NO_LOGIN!',id,TRUE,'AKTIF' FROM roller WHERE rol_adi='STUDENT'
            """,ad,ad+"@ogrenci.ibu.edu.tr"));
        return jdbc.queryForObject("SELECT id FROM kullanicilar WHERE kullanici_adi=?",Integer.class,ad);
    }
    @Test void sohbetMesajVeBildirim(){
        int a=ogrenci(),b=ogrenci();long no=mesaj.ac(a,b).id();assertEquals(no,mesaj.ac(b,a).id());
        var m=mesaj.gonder(a,no,"Merhaba");assertEquals("Merhaba",m.icerik());
        assertEquals(1,mesaj.liste(b).size());assertEquals(1,mesaj.mesajlar(b,no,null).size());
        assertEquals(1L,bildirim.okunmamis(b));assertEquals(0L,bildirim.okunmamis(a));
        mesaj.oku(b,no);assertEquals(0L,bildirim.okunmamis(b));assertEquals(1,bildirim.liste(b,false).size());
    }
    @Test void yabanciSohbetOkuyamaz(){int a=ogrenci(),b=ogrenci(),c=ogrenci();long no=mesaj.ac(a,b).id();assertEquals(404,assertThrows(ResponseStatusException.class,()->mesaj.mesajlar(c,no,null)).getStatusCode().value());}
    @Test void engelMesajiDurdurur(){int a=ogrenci(),b=ogrenci();long no=mesaj.ac(a,b).id();jdbc.update("INSERT INTO kullanici_engelleri(engelleyen_id,engellenen_id) VALUES (?,?)",b,a);assertEquals(403,assertThrows(ResponseStatusException.class,()->mesaj.gonder(a,no,"Test")).getStatusCode().value());}
    @Test void sessizVeTercih(){
        int a=ogrenci(),b=ogrenci();long no=mesaj.ac(a,b).id();mesaj.sessiz(b,no,true);mesaj.gonder(a,no,"Bir");
        assertEquals(0L,bildirim.okunmamis(b));mesaj.sessiz(b,no,false);bildirim.mesajTercihi(b,false);mesaj.gonder(a,no,"Iki");
        assertEquals(0L,bildirim.okunmamis(b));bildirim.mesajTercihi(b,true);mesaj.gonder(a,no,"Uc");assertEquals(1L,bildirim.okunmamis(b));
        assertEquals(3,mesaj.mesajlar(b,no,null).size());assertEquals(1,bildirim.tumunuOku(b));assertEquals(0L,bildirim.okunmamis(b));
    }
    @Test void yabanciBildirimDegistiremez(){int a=ogrenci(),b=ogrenci();long no=mesaj.ac(a,b).id();mesaj.gonder(a,no,"Test");long id=((Number)bildirim.liste(b,true).getFirst().get("id")).longValue();assertEquals(404,assertThrows(ResponseStatusException.class,()->bildirim.oku(a,id)).getStatusCode().value());}
}
