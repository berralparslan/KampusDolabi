package com.kampusdolabi.server.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.util.*;

@Service
public class CuzdanService {
    private final JdbcTemplate jdbc;
    private static final BigDecimal MAX = new BigDecimal("9999999999.99");
    public CuzdanService(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public record Cuzdan(int kullaniciId, BigDecimal bakiye, BigDecimal blokeBakiye, BigDecimal borc) {}
    private record Hesap(String rol, boolean dogrulandi, String durum) {}

    static ResponseStatusException hata(HttpStatus kod, String mesaj) {
        return new ResponseStatusException(kod, mesaj);
    }
    @Transactional(propagation = Propagation.MANDATORY)
    public void hesapKontrol(int id) {
        var hesaplar = jdbc.query("""
            SELECT r.rol_adi, k.email_dogrulandi, k.hesap_durumu
            FROM kullanicilar k JOIN roller r ON r.id=k.rol_id
            WHERE k.id=? FOR UPDATE
            """, (rs,n)->new Hesap(rs.getString(1),rs.getBoolean(2),rs.getString(3)), id);
        if (hesaplar.isEmpty()) throw hata(HttpStatus.NOT_FOUND,"Kullanici bulunamadi.");
        var h=hesaplar.getFirst();
        if (!"STUDENT".equals(h.rol()) || !h.dogrulandi() || !"AKTIF".equals(h.durum()))
            throw hata(HttpStatus.FORBIDDEN,"Aktif ve dogrulanmis ogrenci gerekli.");
    }
    @Transactional(propagation = Propagation.MANDATORY)
    public Cuzdan kilitle(int id) {
        jdbc.update("""
            INSERT INTO sanal_cuzdanlar(kullanici_id) VALUES (?)
            ON DUPLICATE KEY UPDATE kullanici_id=sanal_cuzdanlar.kullanici_id
            """,id);
        return jdbc.queryForObject("""
            SELECT kullanici_id,bakiye,bloke_bakiye,borc FROM sanal_cuzdanlar
            WHERE kullanici_id=? FOR UPDATE
            """, (rs,n)->new Cuzdan(rs.getInt(1),rs.getBigDecimal(2),rs.getBigDecimal(3),rs.getBigDecimal(4)),id);
    }
    @Transactional
    public Cuzdan getir(int id) { hesapKontrol(id); return kilitle(id); }
    @Transactional(readOnly=true)
    public List<Map<String,Object>> hareketler(int id) {
        return jdbc.queryForList("""
            SELECT id,islem_turu,tutar,onceki_bakiye,sonraki_bakiye,
                   onceki_bloke_bakiye,sonraki_bloke_bakiye,aciklama,olusturma_tarihi
            FROM bakiye_hareketleri WHERE kullanici_id=? ORDER BY id DESC LIMIT 100
            """,id);
    }
    @Transactional
    public Cuzdan yukle(int id, BigDecimal tutar, String istekId) {
        if (tutar==null || tutar.signum()<=0 || tutar.scale()>2 || tutar.compareTo(new BigDecimal("10000"))>0 ||
            istekId==null || !istekId.matches("[A-Za-z0-9-]{16,64}"))
            throw hata(HttpStatus.BAD_REQUEST,"Gecersiz temsili yukleme istegi.");
        hesapKontrol(id);
        Cuzdan c=kilitle(id);
        String anahtar="yukle:"+id+":"+istekId;
        var eski=jdbc.queryForList("SELECT tutar FROM bakiye_hareketleri WHERE islem_anahtari=?",BigDecimal.class,anahtar);
        if (!eski.isEmpty()) {
            if (eski.getFirst().compareTo(tutar)!=0) throw hata(HttpStatus.CONFLICT,"Istek anahtari zaten kullanildi.");
            return c;
        }
        return degistir(c,c.bakiye().add(tutar),c.blokeBakiye(),"PARA_YUKLEME",tutar,anahtar,null,"Temsili para yukleme");
    }
    @Transactional(propagation = Propagation.MANDATORY)
    public Cuzdan degistir(Cuzdan c, BigDecimal bakiye, BigDecimal bloke, String tur, BigDecimal tutar,
                          String anahtar, Long odemeId, String aciklama) {
        if (bakiye.signum()<0 || bloke.signum()<0 || bakiye.compareTo(MAX)>0 || bloke.compareTo(MAX)>0)
            throw hata(HttpStatus.CONFLICT,"Yetersiz bakiye veya bakiye siniri.");
        jdbc.update("UPDATE sanal_cuzdanlar SET bakiye=?,bloke_bakiye=? WHERE kullanici_id=?",bakiye,bloke,c.kullaniciId());
        jdbc.update("""
            INSERT INTO bakiye_hareketleri(kullanici_id,islem_turu,tutar,onceki_bakiye,sonraki_bakiye,
              onceki_bloke_bakiye,sonraki_bloke_bakiye,onceki_borc,sonraki_borc,guvenceli_odeme_id,
              aciklama,islem_anahtari) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)
            """,c.kullaniciId(),tur,tutar,c.bakiye(),bakiye,c.blokeBakiye(),bloke,c.borc(),c.borc(),odemeId,aciklama,anahtar);
        return new Cuzdan(c.kullaniciId(),bakiye,bloke,c.borc());
    }
}
