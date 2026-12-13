package com.kampusdolabi.server.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import java.util.*;
import static com.kampusdolabi.server.service.CuzdanService.hata;
import org.springframework.http.HttpStatus;

@Service
public class BildirimService {
    private final JdbcTemplate jdbc;
    public BildirimService(JdbcTemplate jdbc){this.jdbc=jdbc;}
    @Transactional(propagation=Propagation.MANDATORY)
    public void mesajBildir(int alici,int gonderen,long sohbet){
        jdbc.update("""
            INSERT INTO bildirimler(kullanici_id,gonderen_id,bildirim_turu,baslik,icerik,hedef_turu,hedef_id)
            SELECT ?,?,'MESAJ','Yeni mesaj','Yeni bir mesajiniz var.','SOHBET',?
            FROM sohbet_katilimcilari sk
            LEFT JOIN bildirim_tercihleri bt ON bt.kullanici_id=sk.kullanici_id
            WHERE sk.sohbet_id=? AND sk.kullanici_id=? AND sk.sessize_alindi=FALSE
                AND COALESCE(bt.mesaj_bildirimleri,TRUE)=TRUE
            """,alici,gonderen,sohbet,sohbet,alici);
    }
    @Transactional(readOnly=true)
    public List<Map<String,Object>> liste(int id,boolean sadeceOkunmamis){
        return jdbc.queryForList("""
            SELECT id,gonderen_id,bildirim_turu,baslik,icerik,hedef_turu,hedef_id,okundu,okunma_tarihi,olusturma_tarihi
            FROM bildirimler WHERE kullanici_id=? AND (?=FALSE OR okundu=FALSE)
            ORDER BY id DESC LIMIT 100
            """,id,sadeceOkunmamis);
    }
    @Transactional(readOnly=true)
    public long okunmamis(int id){return jdbc.queryForObject("SELECT COUNT(*) FROM bildirimler WHERE kullanici_id=? AND okundu=FALSE",Long.class,id);}
    @Transactional
    public void oku(int id,long bildirim){
        if(jdbc.queryForList("SELECT id FROM bildirimler WHERE id=? AND kullanici_id=? FOR UPDATE",Long.class,bildirim,id).isEmpty())
            throw hata(HttpStatus.NOT_FOUND,"Bildirim bulunamadi.");
        jdbc.update("UPDATE bildirimler SET okundu=TRUE,okunma_tarihi=COALESCE(okunma_tarihi,NOW()) WHERE id=? AND kullanici_id=?",bildirim,id);
    }
    @Transactional
    public int tumunuOku(int id){return jdbc.update("UPDATE bildirimler SET okundu=TRUE,okunma_tarihi=NOW() WHERE kullanici_id=? AND okundu=FALSE",id);}
    @Transactional
    public void mesajTercihi(int id,boolean aktif){
        jdbc.update("INSERT INTO bildirim_tercihleri(kullanici_id,mesaj_bildirimleri) VALUES (?,?) ON DUPLICATE KEY UPDATE mesaj_bildirimleri=?",id,aktif,aktif);
    }
}
