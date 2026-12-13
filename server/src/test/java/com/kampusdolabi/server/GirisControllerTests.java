package com.kampusdolabi.server;

import com.kampusdolabi.server.controller.GirisController;
import com.kampusdolabi.server.dto.request.GirisRequest;
import com.kampusdolabi.server.dto.response.GirisResponse;
import com.kampusdolabi.server.service.GirisService;

import org.junit.jupiter.api.Test;
import org.springframework.mail.MailAuthenticationException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GirisControllerTests {

    private final GirisService service =
        mock(GirisService.class);

    private final GirisController controller =
        new GirisController(service);

    private final GirisRequest request =
        new GirisRequest(
            "test_kullanici",
            "TestSifre123!",
            false
        );

    @Test
    void basariliOgrenciGirisi() {

        when(service.girisYap(request))
            .thenReturn(new GirisResponse(
                true, 1, "test_kullanici",
                "STUDENT", true, "AKTIF",
                "Giris basarili.", "test-token"
            ));

        var cevap = controller.giris(request);

        assertEquals(200, cevap.getStatusCode().value());
        assertTrue(cevap.getBody().basarili());
        assertNotNull(cevap.getBody().token());
    }

    @Test
    void hataliGiris() {

        when(service.girisYap(request))
            .thenReturn(new GirisResponse(
                false, null, null, null,
                false, null, "Giris basarisiz."
            ));

        var cevap = controller.giris(request);

        assertEquals(401, cevap.getStatusCode().value());
        assertFalse(cevap.getBody().basarili());
        assertNull(cevap.getBody().token());
    }

    @Test
    void adminOtpZorunlulugu() {

        when(service.girisYap(request))
            .thenReturn(new GirisResponse(
                false, 3, "test_admin",
                "SUPER_ADMIN", true, "AKTIF",
                "OTP gerekli.",
                null, true, "test-dogrulama-token"
            ));

        var cevap = controller.giris(request);

        assertEquals(202, cevap.getStatusCode().value());
        assertTrue(cevap.getBody().otpGerekli());
        assertNull(cevap.getBody().token());
        assertNotNull(cevap.getBody().dogrulamaToken());
    }

    @Test
    void smtpBaglantiHatasi() {

        when(service.girisYap(request))
            .thenThrow(new MailAuthenticationException(
                "Test SMTP hatasi"
            ));

        var cevap = controller.giris(request);

        assertEquals(503, cevap.getStatusCode().value());
        assertFalse(cevap.getBody().basarili());
        assertNull(cevap.getBody().token());
        assertNull(cevap.getBody().dogrulamaToken());
        assertFalse(cevap.getBody().otpGerekli());

        assertFalse(
            cevap.getBody().mesaj()
                .contains("Test SMTP hatasi")
        );
    }
}