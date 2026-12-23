package com.kampusdolabi.server.service;

import com.kampusdolabi.server.dto.request.ProfilGuncelleRequest;
import com.kampusdolabi.server.dto.response.*;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProfilService {

    private final JdbcTemplate jdbcTemplate;

    public ProfilService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private List<RozetResponse> rozetleriGetir(
            Integer kullaniciId) {

        return jdbcTemplate.query(
            """
            SELECT r.id, r.rozet_kodu,
                   r.ad, r.aciklama, r.ikon_yolu
            FROM kullanici_rozetleri kr
            JOIN rozetler r ON r.id = kr.rozet_id
            WHERE kr.kullanici_id = ?
              AND kr.aktif = TRUE
              AND kr.profilde_goster = TRUE
              AND r.aktif = TRUE
            ORDER BY kr.kazanma_tarihi DESC
            """,
            (rs, rowNum) -> new RozetResponse(
                rs.getInt("id"),
                rs.getString("rozet_kodu"),
                rs.getString("ad"),
                rs.getString("aciklama"),
                rs.getString("ikon_yolu")
            ),
            kullaniciId
        );
    }

@Transactional(readOnly = true)
public ProfilResponse profilGetir(
        Integer kullaniciId) {

    return profilGetir(kullaniciId, false);
}

private ProfilResponse profilGetir(
        Integer kullaniciId,
        boolean kendiProfili) {

        var rozetler = rozetleriGetir(kullaniciId);

        var profiller = jdbcTemplate.query(
            """
            SELECT k.id, k.kullanici_adi,
                   p.profil_fotografi,
                   p.biyografi,
                   g.guven_puani
            FROM kullanicilar k
            JOIN profiller p
                ON p.kullanici_id = k.id
            JOIN kullanici_guven_puanlari g
                ON g.kullanici_id = k.id
            WHERE k.id = ?
              AND (k.email_dogrulandi = TRUE OR ? = TRUE)
              AND k.hesap_durumu IN ('AKTIF','KISITLI')
            """,
            (rs, rowNum) -> new ProfilResponse(
                rs.getInt("id"),
                rs.getString("kullanici_adi"),
                rs.getString("profil_fotografi"),
                rs.getString("biyografi"),
                rs.getInt("guven_puani"),
                rozetler
            ),
             kullaniciId,
            kendiProfili
        );

        if (profiller.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Profil bulunamadi."
            );
        }

        return profiller.getFirst();
    }

    @Transactional(readOnly = true)
    public KendiProfilResponse kendiProfiliniGetir(
            Integer kullaniciId) {

      ProfilResponse profil = profilGetir(kullaniciId, true);

        var bilgiler = jdbcTemplate.query(
            """
            SELECT k.ad, k.soyad, k.email,
                   k.email_dogrulandi,
                   f.ad AS fakulte,
                   b.ad AS bolum,
                   p.boy_cm, p.kilo_kg,
                   p.favoriler_gizli
            FROM kullanicilar k
            JOIN profiller p
                ON p.kullanici_id = k.id
            LEFT JOIN bolumler b
                ON b.id = k.bolum_id
            LEFT JOIN fakulteler f
                ON f.id = b.fakulte_id
            WHERE k.id = ?
            """,
            (rs, rowNum) -> new KendiProfilResponse(
                profil,
                rs.getString("ad"),
                rs.getString("soyad"),
                rs.getString("email"),
                rs.getString("fakulte"),
                rs.getString("bolum"),
                rs.getObject("boy_cm", Integer.class),
                rs.getBigDecimal("kilo_kg"),
                rs.getBoolean("favoriler_gizli"),
                rs.getBoolean("email_dogrulandi")
            ),
            kullaniciId
        );

        if (bilgiler.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Profil bulunamadi."
            );
        }

        return bilgiler.getFirst();
    }

    @Transactional
    public KendiProfilResponse profilGuncelle(
            Integer kullaniciId,
            ProfilGuncelleRequest request) {

        var durumlar = jdbcTemplate.query(
            """
            SELECT id
            FROM kullanicilar
            WHERE id = ?
              AND email_dogrulandi = TRUE
              AND hesap_durumu = 'AKTIF'
            FOR UPDATE
            """,
            (rs, rowNum) -> rs.getInt("id"),
            kullaniciId
        );

        if (durumlar.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Profil guncelleme yetkiniz yok."
            );
        }

        String biyografi = request.biyografi();

        if (biyografi != null) {
            biyografi = biyografi.trim();

            if (biyografi.isEmpty()) {
                biyografi = null;
            }
        }

        jdbcTemplate.update(
            """
            UPDATE profiller
            SET biyografi = ?,
                boy_cm = ?,
                kilo_kg = ?,
                favoriler_gizli = ?,
                guncelleme_tarihi = NOW()
            WHERE kullanici_id = ?
            """,
            biyografi,
            request.boyCm(),
            request.kiloKg(),
            request.favorilerGizli(),
            kullaniciId
        );

        return kendiProfiliniGetir(kullaniciId);
    }

    @Transactional(readOnly = true)
    public ProfilResponse profilGetir(
            Integer goruntuleyenId,
            Integer hedefId) {

        if (!goruntuleyenId.equals(hedefId)) {

            Integer engelSayisi =
                jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM kullanici_engelleri
                    WHERE
                        (engelleyen_id = ?
                         AND engellenen_id = ?)
                    OR
                        (engelleyen_id = ?
                         AND engellenen_id = ?)
                    """,
                    Integer.class,
                    goruntuleyenId,
                    hedefId,
                    hedefId,
                    goruntuleyenId
                );

            if (engelSayisi != null && engelSayisi > 0) {
                throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Profil bulunamadi."
                );
            }
        }

        return profilGetir(hedefId);
    }
}