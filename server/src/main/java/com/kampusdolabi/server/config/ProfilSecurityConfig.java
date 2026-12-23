package com.kampusdolabi.server.config;

import com.kampusdolabi.server.security.OturumAuthenticationFilter;
import com.kampusdolabi.server.service.AdminYetkiService;
import com.kampusdolabi.server.service.OturumService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Configuration
public class ProfilSecurityConfig {

    @Bean
    @Order(2)
   public SecurityFilterChain profilFilterChain(
        HttpSecurity http,
        OturumService oturumService,
        AdminYetkiService adminYetkiService)
        throws Exception {

        http.securityMatcher(
            "/api/profilim",
            "/api/profilim/**",
            "/api/profiller/**"
        );

        http.csrf(AbstractHttpConfigurer::disable);
        http.formLogin(AbstractHttpConfigurer::disable);
        http.httpBasic(AbstractHttpConfigurer::disable);
        http.logout(AbstractHttpConfigurer::disable);
        http.requestCache(AbstractHttpConfigurer::disable);

        http.sessionManagement(session -> session
            .sessionCreationPolicy(
                SessionCreationPolicy.STATELESS
            )
        );

        http.exceptionHandling(errors -> errors

            .authenticationEntryPoint(
                (request, response, exception) ->
                    response.setStatus(401)
            )

            .accessDeniedHandler(
                (request, response, exception) ->
                    response.setStatus(403)
            )
        );

        http.authorizeHttpRequests(auth -> auth

            .requestMatchers(
                HttpMethod.GET,
                "/api/profiller/*"
            ).hasAnyRole(
                "STUDENT",
                "LIMITED_STUDENT"
            )

            .requestMatchers(
                HttpMethod.GET,
                "/api/profilim"
            ).hasAnyRole(
                "STUDENT",
                "LIMITED_STUDENT"
            )

            .requestMatchers(
                HttpMethod.PUT,
                "/api/profilim"
            ).hasRole("STUDENT")

            .anyRequest().denyAll()
        );

http.addFilterBefore(
    new OturumAuthenticationFilter(
        oturumService,
        adminYetkiService
    ),
    AnonymousAuthenticationFilter.class
);

        return http.build();
    }
}