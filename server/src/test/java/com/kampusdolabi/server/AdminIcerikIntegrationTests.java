package com.kampusdolabi.server;

import com.kampusdolabi.server.service.AdminIcerikService;
import com.kampusdolabi.server.enums.IcerikTuru;
import com.kampusdolabi.server.dto.request.IcerikModerasyonRequest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AdminIcerikIntegrationTests {

    @Autowired
    private AdminIcerikService service;

    @Autowired
    private JdbcTemplate jdbc;

    private int kullaniciOlustur(
            String rol, String kullaniciAdi) {

        int sonuc = jdbc.update(
            """
            INSERT INTO kullanicilar
            (
                ad, soyad, kullanici_adi, email,
                sifre_hash, rol_id,
                email_dogrulandi, hesap_durumu
            )
            SELECT
                'Entegrasyon', 'Test', ?, ?,
                '!TEST_ONLY_NO_LOGIN!', id,
                TRUE, 'AKTIF'
            FROM roller
            WHERE rol_adi = ?
            """,
            kullaniciAdi,
            kullaniciAdi + "@ogrenci.ibu.edu.tr",
            rol
        );

        assertEquals(1, sonuc);

        return jdbc.queryForObject(
            """
            SELECT id FROM kullanicilar
            WHERE kullanici_adi = ?
            """,
            Integer.class,
            kullaniciAdi
        );
    }

    private boolean gizliMi(int ilanId) {

        return jdbc.queryForObject(
            """
            SELECT admin_gizlendi
            FROM ilanlar
            WHERE id = ?
            """,
            Boolean.class,
            ilanId
        );
    }

    @Test
    void ilanModerasyonEntegrasyonTesti() {

        String ek = UUID.randomUUID()
            .toString().replace("-", "")
            .substring(0, 12);

        int adminId = kullaniciOlustur(
            "SUPER_ADMIN", "itadm_" + ek
        );

        int ogrenciId = kullaniciOlustur(
            "STUDENT", "itstu_" + ek
        );

        Integer kategoriId = jdbc.queryForObject(
            "SELECT MIN(id) FROM alt_kategoriler",
            Integer.class
        );

        assertNotNull(
            kategoriId,
            "Test icin en az bir alt kategori gerekli."
        );

        String baslik = "Moderasyon Test " + ek;

        assertEquals(1, jdbc.update(
            """
            INSERT INTO ilanlar
            (
                kullanici_id, alt_kategori_id,
                baslik, aciklama, cinsiyet,
                beden, urun_durumu, ilan_durumu,
                admin_gizlendi
            )
            VALUES
            (?, ?, ?, 'Test ilani', 'UNISEX',
             'M', 'IYI', 'AKTIF', FALSE)
            """,
            ogrenciId,
            kategoriId,
            baslik
        ));

        int ilanId = jdbc.queryForObject(
            """
            SELECT id FROM ilanlar
            WHERE kullanici_id = ?
              AND baslik = ?
            """,
            Integer.class,
            ogrenciId,
            baslik
        );

        // 1. Baslangic durumu
        assertFalse(gizliMi(ilanId));

        // 2. Listeleme
        var liste = service.listele(
            adminId, "SUPER_ADMIN",
            IcerikTuru.ILAN,
            baslik, false, ogrenciId, 0, 20
        );

        assertEquals(1, liste.size());

        // 3. Detay goruntuleme
        assertNotNull(service.detay(
            adminId, "SUPER_ADMIN",
            IcerikTuru.ILAN, ilanId
        ));

        // 4. Ilani gizleme
        service.moderasyon(
            adminId, "SUPER_ADMIN",
            IcerikTuru.ILAN, ilanId,
            new IcerikModerasyonRequest(
                true, "Entegrasyon gizleme testi"
            )
        );

        assertTrue(gizliMi(ilanId));

        // 5. Gizli ilan filtreleme
        assertEquals(1, service.listele(
            adminId, "SUPER_ADMIN",
            IcerikTuru.ILAN,
            baslik, true, ogrenciId, 0, 20
        ).size());

        assertTrue(service.listele(
            adminId, "SUPER_ADMIN",
            IcerikTuru.ILAN,
            baslik, false, ogrenciId, 0, 20
        ).isEmpty());

        // 6. Ilani yeniden gorunur yapma
        service.moderasyon(
            adminId, "SUPER_ADMIN",
            IcerikTuru.ILAN, ilanId,
            new IcerikModerasyonRequest(
                false, "Entegrasyon geri yukleme testi"
            )
        );

        assertFalse(gizliMi(ilanId));

        // 7. Admin islem kayitlarini dogrulama
        Integer gizlemeKaydi = jdbc.queryForObject(
            """
            SELECT COUNT(*)
            FROM admin_islem_kayitlari
            WHERE admin_id = ?
              AND hedef_id = ?
              AND hedef_turu = 'ILAN'
              AND islem_turu = 'ICERIK_GIZLEME'
              AND aciklama = 'Entegrasyon gizleme testi'
            """,
            Integer.class,
            adminId, ilanId
        );

        assertEquals(1, gizlemeKaydi);

        Integer geriYuklemeKaydi = jdbc.queryForObject(
            """
            SELECT COUNT(*)
            FROM admin_islem_kayitlari
            WHERE admin_id = ?
              AND hedef_id = ?
              AND hedef_turu = 'ILAN'
              AND islem_turu = 'ICERIK_GERI_YUKLEME'
              AND aciklama = 'Entegrasyon geri yukleme testi'
            """,
            Integer.class,
            adminId, ilanId
        );

        assertEquals(1, geriYuklemeKaydi);
    }
}
