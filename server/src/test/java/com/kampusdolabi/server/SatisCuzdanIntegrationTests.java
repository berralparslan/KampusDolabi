package com.kampusdolabi.server;
import com.kampusdolabi.server.service.CuzdanService;
import com.kampusdolabi.server.service.SatisService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class SatisCuzdanIntegrationTests {
    @Autowired JdbcTemplate jdbc;
    @Autowired CuzdanService cuzdan;
    @Autowired SatisService satis;
    private int ogrenci(){
        String ad="b7_"+UUID.randomUUID().toString().replace("-","").substring(0,12);
        assertEquals(1,jdbc.update("""
          INSERT INTO kullanicilar(ad,soyad,kullanici_adi,email,sifre_hash,rol_id,email_dogrulandi,hesap_durumu)
          SELECT 'Test','B7',?,?,'!TEST_ONLY_NO_LOGIN!',id,TRUE,'AKTIF' FROM roller WHERE rol_adi='STUDENT'
          """,ad,ad+"@ogrenci.ibu.edu.tr"));
        return jdbc.queryForObject("SELECT id FROM kullanicilar WHERE kullanici_adi=?",Integer.class,ad);
    }
    private int ilan(int satici){
        Integer kategori=jdbc.queryForObject("SELECT MIN(id) FROM alt_kategoriler",Integer.class);
        assertNotNull(kategori,"Test icin alt kategori gerekli.");
        String baslik="B7 Test "+UUID.randomUUID();
        assertEquals(1,jdbc.update("""
          INSERT INTO ilanlar(kullanici_id,alt_kategori_id,baslik,aciklama,cinsiyet,beden,urun_durumu,ilan_durumu,admin_gizlendi)
          VALUES (?,?,?,'Test','UNISEX','M','IYI','AKTIF',FALSE)
          """,satici,kategori,baslik));
        int id=jdbc.queryForObject("SELECT id FROM ilanlar WHERE baslik=?",Integer.class,baslik);
        jdbc.update("INSERT INTO ilan_satis(ilan_id,satis_fiyati) VALUES (?,100.00)",id);return id;
    }
    private void para(String beklenen,BigDecimal gercek){assertEquals(0,new BigDecimal(beklenen).compareTo(gercek));}
    @Test void satisVeOdemeAktarimi(){
        int a=ogrenci(),s=ogrenci(),i=ilan(s);
        String key=UUID.randomUUID().toString();
        cuzdan.yukle(a,new BigDecimal("250.00"),key);
        cuzdan.yukle(a,new BigDecimal("250.00"),key);
        para("250",cuzdan.getir(a).bakiye());
        var sip=satis.satinAl(a,i);
        assertEquals("ODEME_ALINDI",sip.durum());
        para("150",cuzdan.getir(a).bakiye());para("100",cuzdan.getir(a).blokeBakiye());
        assertEquals("TESLIMAT_BEKLIYOR",satis.teslimEt(s,sip.id()).durum());
        assertEquals("TAMAMLANDI",satis.onayla(a,sip.id()).durum());
        para("0",cuzdan.getir(a).blokeBakiye());para("100",cuzdan.getir(s).bakiye());
        assertEquals("SATILDI",jdbc.queryForObject("SELECT ilan_durumu FROM ilanlar WHERE id=?",String.class,i));
        assertEquals(3,cuzdan.hareketler(a).size());
        assertEquals(1,cuzdan.hareketler(s).size());
    }
    @Test void iptalVeIade(){
        int a=ogrenci(),s=ogrenci(),i=ilan(s);
        cuzdan.yukle(a,new BigDecimal("150"),UUID.randomUUID().toString());
        var sip=satis.satinAl(a,i);
        assertEquals("IPTAL_EDILDI",satis.iptal(a,sip.id()).durum());
        para("150",cuzdan.getir(a).bakiye());para("0",cuzdan.getir(a).blokeBakiye());
        assertEquals("AKTIF",jdbc.queryForObject("SELECT ilan_durumu FROM ilanlar WHERE id=?",String.class,i));
    }
    @Test void yetersizBakiyeReddedilir(){
        int a=ogrenci(),s=ogrenci(),i=ilan(s);
        assertEquals(409,assertThrows(ResponseStatusException.class,()->satis.satinAl(a,i)).getStatusCode().value());
    }
    @Test void gizliIlanAlinamaz(){
        int a=ogrenci(),s=ogrenci(),i=ilan(s);
        jdbc.update("UPDATE ilanlar SET admin_gizlendi=TRUE WHERE id=?",i);
        assertEquals(404,assertThrows(ResponseStatusException.class,()->satis.satinAl(a,i)).getStatusCode().value());
    }
}
