package com.kampusdolabi.server;
import com.kampusdolabi.server.service.IlanService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.mock.web.MockMultipartFile;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class IlanIntegrationTests {
    @Autowired IlanService service;
    @Autowired JdbcTemplate jdbc;
    int ogrenci(){
        String ad="mit_"+UUID.randomUUID().toString().replace("-","").substring(0,12);
        assertEquals(1,jdbc.update("INSERT INTO kullanicilar(ad,soyad,kullanici_adi,email,sifre_hash,rol_id,email_dogrulandi,hesap_durumu) SELECT 'Ilan','Test',?,?,'!TEST_ONLY_NO_LOGIN!',id,TRUE,'AKTIF' FROM roller WHERE rol_adi='STUDENT'",ad,ad+"@ogrenci.ibu.edu.tr"));
        return jdbc.queryForObject("SELECT id FROM kullanicilar WHERE kullanici_adi=?",Integer.class,ad);
    }
    IlanService.IlanRequest istek(String baslik){
        int k=jdbc.queryForObject("SELECT MIN(a.id) FROM alt_kategoriler a JOIN kategoriler k ON k.id=a.kategori_id WHERE a.aktif AND k.aktif",Integer.class);
        return new IlanService.IlanRequest(k,null,baslik,"Test aciklamasi","UNISEX","M","IYI",null,new BigDecimal("100.00"),new BigDecimal("120.00"),new BigDecimal("10.00"),new BigDecimal("120.00"),new BigDecimal("50.00"),1,10);
    }
    int ilan(int uid,String baslik){return ((Number)service.olustur(uid,istek(baslik)).get("id")).intValue();}
    @Test void olusturmaFiltrelemeVeGuncelleme(){
        int uid=ogrenci(),alici=ogrenci();String baslik="MIT-"+UUID.randomUUID();int id=ilan(uid,baslik);
        assertEquals(1,service.liste(alici,baslik,null,"SATIS",0).size());
        assertEquals(1,service.liste(alici,baslik,null,"TAKAS",0).size());
        assertEquals(1,service.liste(alici,baslik,null,"KIRALAMA",0).size());
        assertEquals(0,new BigDecimal("100.00").compareTo((BigDecimal)service.detay(alici,id).get("satisFiyati")));
        assertEquals("Yeni baslik",service.guncelle(uid,id,istek("Yeni baslik")).get("baslik"));
        assertEquals("PASIF",service.durum(uid,id,false).get("ilanDurumu"));
        assertEquals(404,assertThrows(ResponseStatusException.class,()->service.detay(alici,id)).getStatusCode().value());
    }
    @Test void favoriYorumVeModerasyon(){
        int uid=ogrenci(),alici=ogrenci();String baslik="MIT-"+UUID.randomUUID();int id=ilan(uid,baslik);
        service.favori(alici,id);service.favori(alici,id);assertEquals(1,service.favoriler(alici).size());
        service.yorumEkle(alici,id,"Guzel urun");assertEquals(1,service.yorumlar(uid,id).size());
        jdbc.update("UPDATE ilan_yorumlari SET admin_gizlendi=TRUE WHERE ilan_id=?",id);assertTrue(service.yorumlar(uid,id).isEmpty());
        jdbc.update("UPDATE ilanlar SET admin_gizlendi=TRUE WHERE id=?",id);
        assertTrue(service.liste(alici,baslik,null,null,0).isEmpty());assertTrue(service.favoriler(alici).isEmpty());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->service.detay(alici,id)).getStatusCode().value());
    }
    @Test void baskasininIlaniniDegistiremez(){
        int uid=ogrenci(),alici=ogrenci(),id=ilan(uid,"Yetki testi");
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.guncelle(alici,id,istek("Izinsiz"))).getStatusCode().value());
    }
    @Test void fotografYuklemeVeOkuma() throws Exception {
        int uid=ogrenci(),alici=ogrenci(),id=ilan(uid,"Fotograf testi");
        var buffer=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(4,4,BufferedImage.TYPE_INT_RGB),"png",buffer);
        var result=service.fotografEkle(uid,id,new MockMultipartFile("dosya","test.png","image/png",buffer.toByteArray()));
        int fotoId=((Number)result.get("kapakId")).intValue();assertTrue(service.fotograf(alici,id,fotoId).length>0);
    }
}
