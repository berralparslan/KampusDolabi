package com.kampusdolabi.server;

import com.kampusdolabi.server.service.*;
import com.kampusdolabi.server.enums.IcerikTuru;
import com.kampusdolabi.server.dto.request.IcerikModerasyonRequest;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminIcerikServiceTests {

    private final JdbcTemplate jdbc =
        mock(JdbcTemplate.class);

    private final AdminIslemKayitService kayit =
        mock(AdminIslemKayitService.class);

    private final AdminYetkiService yetki =
        mock(AdminYetkiService.class);

    private final AdminIcerikService service =
        new AdminIcerikService(jdbc, kayit, yetki);

    private void izinVer() {
        when(yetki.yetkiKodlariniGetir(3, "SUPER_ADMIN"))
            .thenReturn(List.of("ICERIK_YONET"));
    }

    @Test
    void ogrenciModerasyonYapamaz() {

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> service.moderasyon(
                1, "STUDENT", IcerikTuru.ILAN, 1,
                new IcerikModerasyonRequest(
                    true, "Test gerekcesi")
            )
        );

        assertEquals(403, hata.getStatusCode().value());
        verifyNoInteractions(jdbc, kayit);
    }

    @Test
    void yetkisizAdminModerasyonYapamaz() {

        when(yetki.yetkiKodlariniGetir(5, "ADMIN"))
            .thenReturn(List.of());

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> service.moderasyon(
                5, "ADMIN", IcerikTuru.REELS, 1,
                new IcerikModerasyonRequest(
                    true, "Test gerekcesi")
            )
        );

        assertEquals(403, hata.getStatusCode().value());
        verifyNoInteractions(jdbc, kayit);
    }

    @Test
    void bosGerekceReddedilir() {

        izinVer();

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> service.moderasyon(
                3, "SUPER_ADMIN", IcerikTuru.ILAN, 1,
                new IcerikModerasyonRequest(true, "")
            )
        );

        assertEquals(400, hata.getStatusCode().value());
        verifyNoInteractions(jdbc, kayit);
    }

    @Test
    void gecersizSayfalamaReddedilir() {

        izinVer();

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> service.listele(
                3, "SUPER_ADMIN",
                IcerikTuru.ILAN,
                null, null, null, 0, 101
            )
        );

        assertEquals(400, hata.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void olmayanIcerikGizlenemez() {

        izinVer();

        when(jdbc.query(
            anyString(),
            org.mockito.ArgumentMatchers
                .<RowMapper<Boolean>>any(),
            eq(999)
        )).thenReturn(List.of());

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> service.moderasyon(
                3, "SUPER_ADMIN", IcerikTuru.ILAN, 999,
                new IcerikModerasyonRequest(
                    true, "Test gerekcesi")
            )
        );

        assertEquals(404, hata.getStatusCode().value());
        verifyNoInteractions(kayit);
    }

    @Test
    void gizliIcerikTekrarGizlenemez() {

        izinVer();

        when(jdbc.query(
            anyString(),
            org.mockito.ArgumentMatchers
                .<RowMapper<Boolean>>any(),
            eq(1)
        )).thenReturn(List.of(true));

        var hata = assertThrows(
            ResponseStatusException.class,
            () -> service.moderasyon(
                3, "SUPER_ADMIN", IcerikTuru.ILAN, 1,
                new IcerikModerasyonRequest(
                    true, "Test gerekcesi")
            )
        );

        assertEquals(409, hata.getStatusCode().value());
        verifyNoInteractions(kayit);
    }
}