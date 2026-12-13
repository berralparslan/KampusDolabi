package com.kampusdolabi.server.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String gonderen;

    public MailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void dogrulamaKoduGonder(
            String email, String kod) {

        SimpleMailMessage mesaj = new SimpleMailMessage();

        mesaj.setFrom(gonderen);
        mesaj.setTo(email);
        mesaj.setSubject("Kampus Dolabi - E-posta Dogrulama");

        mesaj.setText(
            "Dogrulama kodunuz: " + kod
            + "\nKodunuz 5 dakika gecerlidir."
            + "\nBu kodu kimseyle paylasmayiniz."
        );

        mailSender.send(mesaj);
    }

    public void sifreSifirlamaKoduGonder(
            String email, String kod) {

        SimpleMailMessage mesaj = new SimpleMailMessage();

        mesaj.setFrom(gonderen);
        mesaj.setTo(email);
        mesaj.setSubject("Kampus Dolabi - Sifre Sifirlama");

        mesaj.setText(
            "Sifre sifirlama kodunuz: " + kod
            + "\nKodunuz 5 dakika gecerlidir."
            + "\nBu islemi siz istemediyseniz"
            + " e-postayi dikkate almayiniz."
            + "\nKodu kimseyle paylasmayiniz."
        );

        mailSender.send(mesaj);
    }

    public void adminGirisKoduGonder(
                        String email, String kod) {

                SimpleMailMessage mesaj = new SimpleMailMessage();

                mesaj.setFrom(gonderen);
                mesaj.setTo(email);

                mesaj.setSubject(
                                "Kampus Dolabi - Yonetici Giris Dogrulamasi");

                mesaj.setText(
                                "Yonetici giris kodunuz: " + kod
                                                + "\nKodunuz 5 dakika gecerlidir."
                                                + "\nBu kodu kimseyle paylasmayiniz."
                                                + "\nBu girisi siz yapmadiysaniz hesabinizin"
                                                + " guvenligini kontrol ediniz.");

                mailSender.send(mesaj);
        }
}