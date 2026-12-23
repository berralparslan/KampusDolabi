package com.kampusdolabi.server;
import com.kampusdolabi.server.service.CuzdanService;
import com.kampusdolabi.server.service.KiralamaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class KiralamaIntegrationTests {
    @Autowired JdbcTemplate jdbc;
    @Autowired CuzdanService cuzdan;
    @Autowired KiralamaService kiralama;
    private int ogrenci(){
        String ad="b8_"+UUID.randomUUID().toString().replace("-", "").substring(0,12);
        assertEquals(1,jdbc.update("""
          INSERT INTO kullanicilar(ad,soyad,kullanici_adi,email,sifre_hash,rol_id,email_dogrulandi,hesap_durumu)
          SELECT 'Test','B8',?,?,'!TEST_ONLY_NO_LOGIN!',id,TRUE,'AKTIF' FROM roller WHERE rol_adi='STUDENT'
          """,ad,ad+"@ogrenci.ibu.edu.tr"));
        return jdbc.queryForObject("SELECT id FROM kullanicilar WHERE kullanici_adi=?",Integer.class,ad);
    }
    private int ilan(int sahip){
        Integer kategori=jdbc.queryForObject("SELECT MIN(id) FROM alt_kategoriler",Integer.class);assertNotNull(kategori);
        String baslik="B8 Test "+UUID.randomUUID();
        jdbc.update("""
            INSERT INTO ilanlar(kullanici_id,alt_kategori_id,baslik,aciklama,cinsiyet,beden,urun_durumu,ilan_durumu,admin_gizlendi)
            VALUES (?,?,?,'Test','UNISEX','M','IYI','AKTIF',FALSE)
            """,sahip,kategori,baslik);
        int id=jdbc.queryForObject("SELECT id FROM ilanlar WHERE baslik=?",Integer.class,baslik);
        jdbc.update("INSERT INTO ilan_kiralama(ilan_id,gunluk_ucret,tahmini_deger,depozito) VALUES (?,50.00,500.00,100.00)",id);return id;
    }
    private LocalDate bugun(){return jdbc.queryForObject("SELECT CURRENT_DATE",java.sql.Date.class).toLocalDate();}
    private long kabul(int a,int s,int i){var t=kiralama.talepOlustur(a,i,bugun(),bugun().plusDays(1),null);return kiralama.kabul(s,t.id()).id();}
    private void yukle(int a){cuzdan.yukle(a,new BigDecimal("300.00"),UUID.randomUUID().toString());}
    private void para(String beklenen,BigDecimal gercek){assertEquals(0,new BigDecimal(beklenen).compareTo(gercek));}
    @Test void kiralamaTeslimIade(){
        int a=ogrenci(),s=ogrenci(),i=ilan(s);yukle(a);long no=kabul(a,s,i);
        assertEquals("TESLIMAT_BEKLIYOR",kiralama.ode(a,no).durum());para("100",cuzdan.getir(a).bakiye());para("200",cuzdan.getir(a).blokeBakiye());
        String teslim=kiralama.kodOlustur(a,no,"TESLIM").kod();
        assertEquals("KIRALAMA_AKTIF",kiralama.kodOnayla(s,no,"TESLIM",teslim).durum());
        String iade=kiralama.kodOlustur(s,no,"IADE").kod();
        assertEquals("TAMAMLANDI",kiralama.kodOnayla(a,no,"IADE",iade).durum());
        para("200",cuzdan.getir(a).bakiye());para("0",cuzdan.getir(a).blokeBakiye());para("100",cuzdan.getir(s).bakiye());
        assertEquals("AKTIF",jdbc.queryForObject("SELECT ilan_durumu FROM ilanlar WHERE id=?",String.class,i));
        assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM kiralama_teslimatlari WHERE kiralama_islem_id=? AND kod_dogrulandi=TRUE AND durum='TAMAMLANDI'",Integer.class,no));
    }
    @Test void iptalTamIade(){int a=ogrenci(),s=ogrenci(),i=ilan(s);yukle(a);long no=kabul(a,s,i);kiralama.ode(a,no);assertEquals("IPTAL_EDILDI",kiralama.iptal(s,no).durum());para("300",cuzdan.getir(a).bakiye());para("0",cuzdan.getir(a).blokeBakiye());}
    @Test void yetersizBakiye(){int a=ogrenci(),s=ogrenci(),i=ilan(s);long no=kabul(a,s,i);assertEquals(409,assertThrows(ResponseStatusException.class,()->kiralama.ode(a,no)).getStatusCode().value());}
    @Test void yetkisizKod(){int a=ogrenci(),s=ogrenci(),i=ilan(s);yukle(a);long no=kabul(a,s,i);kiralama.ode(a,no);assertEquals(403,assertThrows(ResponseStatusException.class,()->kiralama.kodOlustur(s,no,"TESLIM")).getStatusCode().value());}
    @Test void ikinciKiralamaEngellenir(){int a=ogrenci(),b=ogrenci(),s=ogrenci(),i=ilan(s);yukle(a);yukle(b);long no=kabul(a,s,i),no2=kabul(b,s,i);kiralama.ode(a,no);assertEquals(409,assertThrows(ResponseStatusException.class,()->kiralama.ode(b,no2)).getStatusCode().value());}
}
