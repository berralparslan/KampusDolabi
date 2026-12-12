package com.kampusdolabi.server.config;

import com.kampusdolabi.server.security.OturumAuthenticationFilter;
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
public class OturumSecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain oturumFilterChain(
            HttpSecurity http,
            OturumService oturumService)
            throws Exception {

        http.securityMatcher(
                "/api/auth/oturum",
                "/api/auth/cikis");

        http.csrf(AbstractHttpConfigurer::disable);
        http.formLogin(AbstractHttpConfigurer::disable);
        http.httpBasic(AbstractHttpConfigurer::disable);
        http.logout(AbstractHttpConfigurer::disable);
        http.requestCache(AbstractHttpConfigurer::disable);

        http.sessionManagement(session -> session
                .sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS));

        http.exceptionHandling(errors -> errors

                .authenticationEntryPoint(
                        (request, response, exception) -> response.setStatus(401))

                .accessDeniedHandler(
                        (request, response, exception) -> response.setStatus(403)));

        http.authorizeHttpRequests(auth -> auth

                .requestMatchers(
                        HttpMethod.GET,
                        "/api/auth/oturum")
                .hasAnyRole("STUDENT",
                        "LIMITED_STUDENT",
                        "ADMIN",
                        "SUPER_ADMIN")

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/auth/cikis")
                .hasAnyRole("STUDENT",
                        "LIMITED_STUDENT",
                        "ADMIN",
                        "SUPER_ADMIN")

                .anyRequest().denyAll());

        http.addFilterBefore(
                new OturumAuthenticationFilter(oturumService),
                AnonymousAuthenticationFilter.class);

        return http.build();
    }
}