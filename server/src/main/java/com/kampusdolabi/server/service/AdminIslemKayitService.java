package com.kampusdolabi.server.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

@Service
public class AdminIslemKayitService {

    private final JdbcTemplate jdbcTemplate;

    public AdminIslemKayitService(
            JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void kullaniciIslemiKaydet(
            int adminId,
            int kullaniciId,
            String islemTuru,
            String oncekiDurum,
            String sonrakiDurum,
            String aciklama) {

        jdbcTemplate.update(
            """
            INSERT INTO admin_islem_kayitlari
            (
                admin_id,
                islem_turu,
                hedef_turu,
                hedef_id,
                onceki_deger,
                sonraki_deger,
                aciklama
            )
            VALUES (
                ?, ?, 'KULLANICI', ?,
                JSON_OBJECT('hesapDurumu', ?),
                JSON_OBJECT('hesapDurumu', ?),
                ?
            )
            """,
            adminId,
            islemTuru,
            kullaniciId,
            oncekiDurum,
            sonrakiDurum,
            aciklama
        );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void rolDegisikligiKaydet(
            int adminId,
            int kullaniciId,
            String eskiRol,
            String yeniRol,
            String gerekce) {

        jdbcTemplate.update(
            """
            INSERT INTO admin_islem_kayitlari
            (
                admin_id,
                islem_turu,
                hedef_turu,
                hedef_id,
                onceki_deger,
                sonraki_deger,
                aciklama
            )
            VALUES (
                ?, 'ROL_DEGISIKLIGI',
                'KULLANICI', ?,
                JSON_OBJECT('rol', ?),
                JSON_OBJECT('rol', ?),
                ?
            )
            """,
            adminId,
            kullaniciId,
            eskiRol,
            yeniRol,
            gerekce
        );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void icerikIslemiKaydet(
            int adminId,
            String icerikTuru,
            int icerikId,
            boolean oncekiGizlilik,
            boolean sonrakiGizlilik,
            String gerekce) {

        jdbcTemplate.update(
            """
            INSERT INTO admin_islem_kayitlari
            (
                admin_id,
                islem_turu,
                hedef_turu,
                hedef_id,
                onceki_deger,
                sonraki_deger,
                aciklama
            )
            VALUES (
                ?, ?, ?, ?,
                JSON_OBJECT('adminGizlendi', ?),
                JSON_OBJECT('adminGizlendi', ?),
                ?
            )
            """,
            adminId,
            sonrakiGizlilik
                ? "ICERIK_GIZLEME"
                : "ICERIK_GERI_YUKLEME",
            icerikTuru,
            icerikId,
            oncekiGizlilik,
            sonrakiGizlilik,
            gerekce
        );
    }
}