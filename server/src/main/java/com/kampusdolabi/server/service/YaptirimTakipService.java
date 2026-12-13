package com.kampusdolabi.server.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class YaptirimTakipService {

    private static final Logger logger =
        LoggerFactory.getLogger(
            YaptirimTakipService.class
        );

    private final JdbcTemplate jdbcTemplate;
    private final AdminYaptirimService yaptirimService;

    public YaptirimTakipService(
            JdbcTemplate jdbcTemplate,
            AdminYaptirimService yaptirimService) {

        this.jdbcTemplate = jdbcTemplate;
        this.yaptirimService = yaptirimService;
    }

    @Scheduled(
        fixedDelay = 60000,
        initialDelay = 5000
    )
    public void yaptirimlariKontrolEt() {

        var kullanicilar = jdbcTemplate.queryForList(
            """
            SELECT DISTINCT kullanici_id
            FROM kullanici_yaptirimlari
            WHERE durum = 'AKTIF'
              AND yaptirim_turu IN (
                  'ISLEM_KISITLAMASI',
                  'HESAP_ASKIYA_ALMA'
              )
              AND bitis_tarihi <= NOW()
            """,
            Integer.class
        );

        for (Integer kullaniciId : kullanicilar) {

            try {

                yaptirimService
                    .suresiDolanYaptirimlariBitir(
                        kullaniciId
                    );

            } catch (RuntimeException e) {

                logger.warn(
                    "Yaptirim sure kontrolu basarisiz. Kullanici ID: {}",
                    kullaniciId
                );
            }
        }
    }
}