package com.kampusdolabi.server.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

        @Bean
        public SecurityFilterChain securityFilterChain(
                        HttpSecurity http) throws Exception {

                http.csrf(csrf -> csrf
                                .ignoringRequestMatchers(
                                                "/api/auth/kayit",
                                                "/api/auth/kod-gonder",
                                                "/api/auth/email-dogrula",
                                                "/api/auth/giris",
                                                "/api/auth/sifremi-unuttum",
                                                "/api/auth/sifre-sifirla",
                                                "/api/auth/sifre-sifirla",
                                                "/api/auth/admin-otp-dogrula"));

                http.authorizeHttpRequests(auth -> auth

                                .dispatcherTypeMatchers(
                                                DispatcherType.ERROR)
                                .permitAll()

                                .requestMatchers(
                                                HttpMethod.GET,
                                                "/api/test")
                                .permitAll()

                                .requestMatchers(
                                                HttpMethod.POST,
                                                "/api/auth/kayit",
                                                "/api/auth/kod-gonder",
                                                "/api/auth/email-dogrula",
                                                "/api/auth/giris",
                                                "/api/auth/sifremi-unuttum",
                                                "/api/auth/sifre-sifirla",
                                                "/api/auth/sifre-sifirla",
                                                "/api/auth/admin-otp-dogrula")
                                .permitAll()

                                .requestMatchers(
                                                HttpMethod.GET,
                                                "/api/universiteler",
                                                "/api/universiteler/*/fakulteler",
                                                "/api/universiteler/*/kampusler",
                                                "/api/fakulteler/*/bolumler")
                                .permitAll()

                                .anyRequest().authenticated());

                return http.build();
        }
}