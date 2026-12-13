package com.kampusdolabi.server.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.util.*;

@Service
public class IlanService {
    private final JdbcTemplate jdbc;
    private final IlanFotografStorageService storage;
    public IlanService(JdbcTemplate jdbc, IlanFotografStorageService storage) {
        this.jdbc = jdbc; this.storage = storage;
    }
    public record IlanRequest(Integer altKategoriId, Integer markaId, String baslik,
        String aciklama, String cinsiyet, String beden, String urunDurumu,
        String kusurAciklamasi, BigDecimal satisFiyati, BigDecimal takasDegeri,
        BigDecimal gunlukUcret, BigDecimal kiralamaDegeri, BigDecimal depozito,
        Integer minimumGun, Integer maksimumGun) {}
    private ResponseStatusException hata(HttpStatus durum, String mesaj) {
        return new ResponseStatusException(durum, mesaj);
    }
    private void kontrol(boolean kosul, String mesaj) {
        if (!kosul) throw hata(HttpStatus.BAD_REQUEST, mesaj);
    }
    private String metin(String s, int max) {
        kontrol(s != null && !s.isBlank() && s.strip().length() <= max, "Gecersiz metin.");
        return s.strip();
    }
    private boolean para(BigDecimal n) {
        return n != null && n.signum() > 0 && n.compareTo(new BigDecimal("99999999.99")) <= 0 && n.stripTrailingZeros().scale() <= 2;
    }
    private void dogrula(IlanRequest r) {
        kontrol(r != null, "Ilan bilgisi gerekli.");
        metin(r.baslik(),100); metin(r.aciklama(),1000); metin(r.beden(),30);
        kontrol(r.cinsiyet()!=null && Set.of("KADIN","ERKEK","UNISEX").contains(r.cinsiyet()),"Gecersiz cinsiyet.");
        kontrol(r.urunDurumu()!=null && Set.of("ETIKETLI_YENI","ETIKETSIZ_YENI","COK_IYI","IYI","KULLANILMIS").contains(r.urunDurumu()),"Gecersiz urun durumu.");
        kontrol(r.kusurAciklamasi()==null || r.kusurAciklamasi().length()<=1000,"Kusur aciklamasi cok uzun.");
        kontrol(r.altKategoriId()!=null && jdbc.queryForObject("SELECT COUNT(*) FROM alt_kategoriler a JOIN kategoriler k ON k.id=a.kategori_id WHERE a.id=? AND a.aktif AND k.aktif",Integer.class,r.altKategoriId())==1,"Gecersiz kategori.");
        kontrol(r.markaId()==null || jdbc.queryForObject("SELECT COUNT(*) FROM markalar WHERE id=? AND aktif",Integer.class,r.markaId())==1,"Gecersiz marka.");
        kontrol(r.satisFiyati()==null || para(r.satisFiyati()),"Gecersiz satis fiyati.");
        kontrol(r.takasDegeri()==null || para(r.takasDegeri()),"Gecersiz takas degeri.");
        boolean kiralama=r.gunlukUcret()!=null || r.kiralamaDegeri()!=null || r.depozito()!=null;
        if(kiralama) {
            kontrol(para(r.gunlukUcret()) && para(r.kiralamaDegeri()) && para(r.depozito()) && r.depozito().compareTo(r.kiralamaDegeri())<=0,"Kiralama bilgileri gecersiz.");
            int min=r.minimumGun()==null?1:r.minimumGun(), max=r.maksimumGun()==null?30:r.maksimumGun();
            kontrol(min>=1 && max<=30 && min<=max,"Kiralama gun araligi gecersiz.");
        }
        kontrol(r.satisFiyati()!=null || r.takasDegeri()!=null || kiralama,"En az bir islem secenegi gerekli.");
    }
    private void secenekler(int id,IlanRequest r) {
        if(r.satisFiyati()!=null) jdbc.update("INSERT INTO ilan_satis(ilan_id,satis_fiyati,aktif,teklif_acik) VALUES (?,?,TRUE,FALSE) ON DUPLICATE KEY UPDATE satis_fiyati=?,aktif=TRUE,teklif_acik=FALSE",id,r.satisFiyati(),r.satisFiyati());
        else jdbc.update("UPDATE ilan_satis SET aktif=FALSE WHERE ilan_id=?",id);
        if(r.takasDegeri()!=null) jdbc.update("INSERT INTO ilan_takas(ilan_id,tahmini_deger,aktif,para_farki_acik) VALUES (?,?,TRUE,FALSE) ON DUPLICATE KEY UPDATE tahmini_deger=?,aktif=TRUE,para_farki_acik=FALSE",id,r.takasDegeri(),r.takasDegeri());
        else jdbc.update("UPDATE ilan_takas SET aktif=FALSE WHERE ilan_id=?",id);
        if(r.gunlukUcret()!=null) {
            int min=r.minimumGun()==null?1:r.minimumGun(),max=r.maksimumGun()==null?30:r.maksimumGun();
            jdbc.update("""
                INSERT INTO ilan_kiralama(ilan_id,gunluk_ucret,tahmini_deger,depozito,minimum_gun,maksimum_gun,aktif)
                VALUES (?,?,?,?,?,?,TRUE) ON DUPLICATE KEY UPDATE gunluk_ucret=?,tahmini_deger=?,depozito=?,minimum_gun=?,maksimum_gun=?,aktif=TRUE
                """,id,r.gunlukUcret(),r.kiralamaDegeri(),r.depozito(),min,max,r.gunlukUcret(),r.kiralamaDegeri(),r.depozito(),min,max);
        } else jdbc.update("UPDATE ilan_kiralama SET aktif=FALSE WHERE ilan_id=?",id);
    }
    private static final String SELECT = """
        SELECT i.id,i.kullanici_id AS kullaniciId,k.kullanici_adi AS kullaniciAdi,
          i.alt_kategori_id AS altKategoriId,a.ad AS kategori,i.marka_id AS markaId,i.baslik,i.aciklama,i.cinsiyet,i.beden,
          i.urun_durumu AS urunDurumu,i.kusur_aciklamasi AS kusurAciklamasi,i.ilan_durumu AS ilanDurumu,
          i.admin_gizlendi AS adminGizlendi,i.yorumlar_acik AS yorumlarAcik,
          s.satis_fiyati AS satisFiyati,t.tahmini_deger AS takasDegeri,r.gunluk_ucret AS gunlukUcret,
          r.tahmini_deger AS kiralamaDegeri,r.depozito,r.minimum_gun AS minimumGun,r.maksimum_gun AS maksimumGun,
          (SELECT f.id FROM ilan_fotograflari f WHERE f.ilan_id=i.id ORDER BY f.kapak_fotografi DESC,f.sira LIMIT 1) AS kapakId
        FROM ilanlar i JOIN kullanicilar k ON k.id=i.kullanici_id JOIN alt_kategoriler a ON a.id=i.alt_kategori_id
        LEFT JOIN ilan_satis s ON s.ilan_id=i.id AND s.aktif
        LEFT JOIN ilan_takas t ON t.ilan_id=i.id AND t.aktif
        LEFT JOIN ilan_kiralama r ON r.ilan_id=i.id AND r.aktif
        """;
    private static final String GORUNUR = """
        i.ilan_durumu='AKTIF' AND NOT i.admin_gizlendi AND k.hesap_durumu='AKTIF' AND k.email_dogrulandi
        AND NOT EXISTS(SELECT 1 FROM kullanici_engelleri e WHERE (e.engelleyen_id=? AND e.engellenen_id=i.kullanici_id) OR (e.engellenen_id=? AND e.engelleyen_id=i.kullanici_id))
        """;
    public List<Map<String,Object>> kategoriler() {
        return jdbc.queryForList("SELECT a.id,a.ad,k.id AS kategoriId,k.ad AS kategori FROM alt_kategoriler a JOIN kategoriler k ON k.id=a.kategori_id WHERE a.aktif AND k.aktif ORDER BY k.sira,a.sira,a.id");
    }
    public List<Map<String,Object>> markalar() {return jdbc.queryForList("SELECT id,ad FROM markalar WHERE aktif ORDER BY ad");}
    @Transactional(readOnly=true)
    public List<Map<String,Object>> liste(int uid,String arama,Integer kategori,String tur,int sayfa) {
        kontrol(sayfa>=0 && sayfa<=10000 && (arama==null || arama.length()<=100),"Gecersiz filtre.");
        StringBuilder q=new StringBuilder(SELECT+" WHERE "+GORUNUR);
        List<Object> p=new ArrayList<>(List.of(uid,uid));
        if(arama!=null && !arama.isBlank()){q.append(" AND (LOCATE(?,i.baslik)>0 OR LOCATE(?,i.aciklama)>0)");p.add(arama.strip());p.add(arama.strip());}
        if(kategori!=null){q.append(" AND i.alt_kategori_id=?");p.add(kategori);}
        if(tur!=null && !tur.isBlank()) switch(tur){case "SATIS" -> q.append(" AND s.ilan_id IS NOT NULL");case "TAKAS" -> q.append(" AND t.ilan_id IS NOT NULL");case "KIRALAMA" -> q.append(" AND r.ilan_id IS NOT NULL");default -> throw hata(HttpStatus.BAD_REQUEST,"Gecersiz islem turu.");}
        q.append(" ORDER BY i.id DESC LIMIT 30 OFFSET ?");p.add(sayfa*30);
        return jdbc.queryForList(q.toString(),p.toArray());
    }
    @Transactional(readOnly=true)
    public List<Map<String,Object>> benim(int uid){return jdbc.queryForList(SELECT+" WHERE i.kullanici_id=? ORDER BY i.id DESC LIMIT 100",uid);}
    @Transactional(readOnly=true)
    public Map<String,Object> detay(int uid,int id) {
        var rows=jdbc.queryForList(SELECT+" WHERE i.id=? AND (i.kullanici_id=? OR ("+GORUNUR+"))",id,uid,uid,uid);
        if(rows.isEmpty()) throw hata(HttpStatus.NOT_FOUND,"Ilan bulunamadi.");
        var sonuc=new LinkedHashMap<>(rows.getFirst());
        sonuc.put("fotograflar",jdbc.queryForList("SELECT id,sira,kapak_fotografi AS kapakFotografi,kusur_fotografi AS kusurFotografi FROM ilan_fotograflari WHERE ilan_id=? ORDER BY sira",id));
        return sonuc;
    }
    @Transactional
    public Map<String,Object> olustur(int uid,IlanRequest r){
        dogrula(r);
        jdbc.update("INSERT INTO ilanlar(kullanici_id,alt_kategori_id,marka_id,baslik,aciklama,cinsiyet,beden,urun_durumu,kusur_aciklamasi,ilan_durumu) VALUES (?,?,?,?,?,?,?,?,?,'AKTIF')",uid,r.altKategoriId(),r.markaId(),r.baslik().strip(),r.aciklama().strip(),r.cinsiyet(),r.beden().strip(),r.urunDurumu(),r.kusurAciklamasi());
        int id=jdbc.queryForObject("SELECT LAST_INSERT_ID()",Integer.class);
        secenekler(id,r);return detay(uid,id);
    }
    private void sahibiDuzenlenebilir(int uid,int id){
        var rows=jdbc.queryForList("SELECT kullanici_id,ilan_durumu,CAST(admin_gizlendi AS UNSIGNED) AS gizli FROM ilanlar WHERE id=? FOR UPDATE",id);
        if(rows.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Ilan bulunamadi.");
        var row=rows.getFirst();
        if(((Number)row.get("kullanici_id")).intValue()!=uid)throw hata(HttpStatus.FORBIDDEN,"Bu ilan size ait degil.");
        if(((Number)row.get("gizli")).intValue()!=0 || !Set.of("AKTIF","PASIF","TASLAK").contains(row.get("ilan_durumu")))throw hata(HttpStatus.CONFLICT,"Ilan su anda degistirilemez.");
    }
    @Transactional
    public Map<String,Object> guncelle(int uid,int id,IlanRequest r){
        sahibiDuzenlenebilir(uid,id);dogrula(r);
        jdbc.update("UPDATE ilanlar SET alt_kategori_id=?,marka_id=?,baslik=?,aciklama=?,cinsiyet=?,beden=?,urun_durumu=?,kusur_aciklamasi=? WHERE id=?",r.altKategoriId(),r.markaId(),r.baslik().strip(),r.aciklama().strip(),r.cinsiyet(),r.beden().strip(),r.urunDurumu(),r.kusurAciklamasi(),id);
        secenekler(id,r);return detay(uid,id);
    }
    @Transactional
    public Map<String,Object> durum(int uid,int id,boolean aktif){
        sahibiDuzenlenebilir(uid,id);jdbc.update("UPDATE ilanlar SET ilan_durumu=? WHERE id=?",aktif?"AKTIF":"PASIF",id);return detay(uid,id);
    }
    private void gorunur(int uid,int id){
        if(jdbc.queryForList("SELECT i.id FROM ilanlar i JOIN kullanicilar k ON k.id=i.kullanici_id WHERE i.id=? AND "+GORUNUR,id,uid,uid).isEmpty())throw hata(HttpStatus.NOT_FOUND,"Ilan bulunamadi.");
    }
    @Transactional
    public void favori(int uid,int id){gorunur(uid,id);jdbc.update("INSERT INTO ilan_favorileri(kullanici_id,ilan_id) VALUES (?,?) ON DUPLICATE KEY UPDATE ilan_id=ilan_favorileri.ilan_id",uid,id);}
    @Transactional
    public void favoriSil(int uid,int id){jdbc.update("DELETE FROM ilan_favorileri WHERE kullanici_id=? AND ilan_id=?",uid,id);}
    @Transactional(readOnly=true)
    public List<Map<String,Object>> favoriler(int uid){return jdbc.queryForList(SELECT+" JOIN ilan_favorileri f ON f.ilan_id=i.id WHERE f.kullanici_id=? AND "+GORUNUR+" ORDER BY f.eklenme_tarihi DESC LIMIT 100",uid,uid,uid);}
    @Transactional(readOnly=true)
    public List<Map<String,Object>> yorumlar(int uid,int id){
        gorunur(uid,id);
        return jdbc.queryForList("""
            SELECT y.id,y.kullanici_id AS kullaniciId,k.kullanici_adi AS kullaniciAdi,y.yorum,y.olusturma_tarihi AS olusturmaTarihi
            FROM ilan_yorumlari y JOIN kullanicilar k ON k.id=y.kullanici_id
            WHERE y.ilan_id=? AND NOT y.admin_gizlendi AND NOT y.gizlendi AND NOT y.silindi
            AND k.hesap_durumu='AKTIF' AND k.email_dogrulandi
            AND NOT EXISTS(SELECT 1 FROM kullanici_engelleri e WHERE (e.engelleyen_id=? AND e.engellenen_id=y.kullanici_id) OR (e.engellenen_id=? AND e.engelleyen_id=y.kullanici_id))
            ORDER BY y.id DESC LIMIT 100
            """,id,uid,uid);
    }
    @Transactional
    public void yorumEkle(int uid,int id,String yorum){
        gorunur(uid,id);kontrol(jdbc.queryForObject("SELECT yorumlar_acik FROM ilanlar WHERE id=?",Boolean.class,id),"Yorumlar kapali.");
        jdbc.update("INSERT INTO ilan_yorumlari(ilan_id,kullanici_id,yorum) VALUES (?,?,?)",id,uid,metin(yorum,500));
    }
    @Transactional
    public void yorumSil(int uid,int id,int yorumId){
        if(jdbc.update("UPDATE ilan_yorumlari SET silindi=TRUE WHERE id=? AND ilan_id=? AND kullanici_id=? AND NOT silindi",yorumId,id,uid)!=1)throw hata(HttpStatus.NOT_FOUND,"Yorum bulunamadi.");
    }
    @Transactional
    public Map<String,Object> fotografEkle(int uid,int id,MultipartFile dosya){
        sahibiDuzenlenebilir(uid,id);
        var siralar=jdbc.queryForList("SELECT sira FROM ilan_fotograflari WHERE ilan_id=?",Integer.class,id);
        int sira=1;while(siralar.contains(sira))sira++;
        kontrol(sira<=8,"En fazla 8 fotograf yuklenebilir.");
        String ad=storage.kaydet(dosya);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
            public void afterCompletion(int status){if(status==STATUS_ROLLED_BACK)guvenliSil(ad);}
        });
        int boyut=storage.oku(ad).length;
        jdbc.update("INSERT INTO ilan_fotograflari(ilan_id,dosya_yolu,dosya_formati,dosya_boyutu,sira,kapak_fotografi) VALUES (?,?,'PNG',?,?,?)",id,ad,boyut,sira,siralar.isEmpty());
        return detay(uid,id);
    }
    @Transactional(readOnly=true)
    public byte[] fotograf(int uid,int id,int fotoId){
        detay(uid,id);
        var rows=jdbc.queryForList("SELECT dosya_yolu FROM ilan_fotograflari WHERE ilan_id=? AND id=?",String.class,id,fotoId);
        if(rows.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Fotograf bulunamadi.");return storage.oku(rows.getFirst());
    }
    @Transactional
    public void fotografSil(int uid,int id,int fotoId){
        sahibiDuzenlenebilir(uid,id);
        var rows=jdbc.queryForList("SELECT dosya_yolu FROM ilan_fotograflari WHERE ilan_id=? AND id=?",String.class,id,fotoId);
        if(rows.isEmpty())throw hata(HttpStatus.NOT_FOUND,"Fotograf bulunamadi.");
        String ad=rows.getFirst();jdbc.update("DELETE FROM ilan_fotograflari WHERE ilan_id=? AND id=?",id,fotoId);
        if(jdbc.queryForObject("SELECT COUNT(*) FROM ilan_fotograflari WHERE ilan_id=? AND kapak_fotografi",Integer.class,id)==0)
            jdbc.update("UPDATE ilan_fotograflari SET kapak_fotografi=TRUE WHERE ilan_id=? ORDER BY sira LIMIT 1",id);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){public void afterCommit(){guvenliSil(ad);}});
    }
    private void guvenliSil(String ad){try{storage.sil(ad);}catch(RuntimeException e){org.slf4j.LoggerFactory.getLogger(IlanService.class).warn("Ilan fotografi temizlenemedi.",e);}}
}
