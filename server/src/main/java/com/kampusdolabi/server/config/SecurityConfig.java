package com.kampusdolabi.server.config;

import com.kampusdolabi.server.security.OturumAuthenticationFilter;
import com.kampusdolabi.server.service.OturumService;
import com.kampusdolabi.server.service.AdminYetkiService;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public UserDetailsService userDetailsService() {

        return username -> {
            throw new UsernameNotFoundException(
                "Varsayilan kimlik dogrulama devre disidir."
            );
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            OturumService oturumService,
            AdminYetkiService adminYetkiService)
            throws Exception {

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

            .dispatcherTypeMatchers(
                DispatcherType.ERROR
            ).permitAll()

            .requestMatchers(
                HttpMethod.GET,
                "/api/test"
            ).permitAll()

            .requestMatchers(
                HttpMethod.POST,
                "/api/auth/kayit",
                "/api/auth/kod-gonder",
                "/api/auth/email-dogrula",
                "/api/auth/giris",
                "/api/auth/sifremi-unuttum",
                "/api/auth/sifre-sifirla",
                "/api/auth/admin-otp-dogrula"
            ).permitAll()

            .requestMatchers(
                HttpMethod.GET,
                "/api/universiteler",
                "/api/universiteler/*/fakulteler",
                "/api/universiteler/*/kampusler",
                "/api/fakulteler/*/bolumler"
            ).permitAll()

            .requestMatchers(
                HttpMethod.GET,
                "/api/auth/oturum"
            ).hasAnyRole(
                "STUDENT",
                "UNVERIFIED_STUDENT",
                "RESTRICTED_STUDENT",
                "ADMIN",
                "SUPER_ADMIN"
            )

            .requestMatchers(
                HttpMethod.POST,
                "/api/auth/cikis"
            ).hasAnyRole(
                "STUDENT",
                "UNVERIFIED_STUDENT",
                "RESTRICTED_STUDENT",
                "ADMIN",
                "SUPER_ADMIN"
            )

            .requestMatchers(
                HttpMethod.GET,
                "/api/admin/yetkilerim"
            ).hasAnyRole(
                "ADMIN",
                "SUPER_ADMIN"
            )

            .requestMatchers(
                HttpMethod.GET,
                "/api/admin/kullanicilar",
                "/api/admin/kullanicilar/*"
            ).hasAuthority(
                "ADMIN_PERMISSION_KULLANICI_GORUNTULE"
            )

            .requestMatchers(
                HttpMethod.GET,
                "/api/admin/kullanicilar/*/yaptirimlar"
            ).hasAuthority(
                "ADMIN_PERMISSION_KULLANICI_GORUNTULE"
            )

            .requestMatchers(
                HttpMethod.POST,
                "/api/admin/kullanicilar/*/yaptirimlar",
                "/api/admin/kullanicilar/*/yaptirimlar/*/kaldir"
            ).hasAuthority(
                "ADMIN_PERMISSION_KULLANICI_KISITLA"
            )

            .requestMatchers(
                HttpMethod.GET,
                "/api/admin/onay-talepleri"
            ).hasAnyRole(
                "ADMIN", "SUPER_ADMIN"
            )

            .requestMatchers(
                HttpMethod.POST,
                "/api/admin/onay-talepleri"
            ).hasAnyRole(
                "ADMIN", "SUPER_ADMIN"
            )

            .requestMatchers(
                HttpMethod.POST,
                "/api/admin/onay-talepleri/*/karar"
            ).hasRole("SUPER_ADMIN")

            .requestMatchers(
                HttpMethod.GET,
                "/api/profilim",
                "/api/profiller/*",
                "/api/profiller/*/fotograf"
            ).hasAnyRole(
                "STUDENT",
                "UNVERIFIED_STUDENT",
                "RESTRICTED_STUDENT"
            )

            .requestMatchers(
                HttpMethod.PUT,
                "/api/profilim"
            ).hasRole("STUDENT")

            .requestMatchers(
                HttpMethod.POST,
                "/api/profilim/fotograf"
            ).hasRole("STUDENT")

            .requestMatchers(
                HttpMethod.DELETE,
                "/api/profilim/fotograf"
            ).hasRole("STUDENT")

            .requestMatchers(
                HttpMethod.GET,
                "/api/admin/icerikler/*",
                "/api/admin/icerikler/*/*"
            ).hasAuthority(
                "ADMIN_PERMISSION_ICERIK_YONET"
            )

            .requestMatchers(
                HttpMethod.POST,
                "/api/admin/icerikler/*/*/moderasyon"
            ).hasAuthority(
                "ADMIN_PERMISSION_ICERIK_YONET"
            )

            .requestMatchers(HttpMethod.GET,
                "/api/cuzdan", "/api/cuzdan/hareketler",
                "/api/satis/siparisler"
            ).hasRole("STUDENT")

            .requestMatchers(HttpMethod.POST,
                "/api/cuzdan/yukle",
                "/api/satis/ilanlar/*/satin-al",
                "/api/satis/siparisler/*/teslim-et",
                "/api/satis/siparisler/*/onayla",
                "/api/satis/siparisler/*/iptal"
            ).hasRole("STUDENT")

            .requestMatchers(HttpMethod.GET, "/api/kiralama/talepler").hasRole("STUDENT")
            .requestMatchers(HttpMethod.POST,
                "/api/kiralama/ilanlar/*/talep",
                "/api/kiralama/talepler/*/kabul", "/api/kiralama/talepler/*/reddet",
                "/api/kiralama/islemler/*/ode", "/api/kiralama/islemler/*/iptal",
                "/api/kiralama/islemler/*/*/kod", "/api/kiralama/islemler/*/*/onay"
            ).hasRole("STUDENT")
            .requestMatchers(
                HttpMethod.GET,
                "/api/kategoriler", "/api/markalar", "/api/ilanlar", "/api/ilanlarim",
                "/api/ilanlar/*", "/api/favorilerim/ilanlar", "/api/ilanlar/*/yorumlar",
                "/api/ilanlar/*/fotograflar/*"
            ).hasRole("STUDENT")
            .requestMatchers(
                HttpMethod.POST,
                "/api/ilanlar", "/api/ilanlar/*/favori", "/api/ilanlar/*/yorumlar",
                "/api/ilanlar/*/fotograflar"
            ).hasRole("STUDENT")
            .requestMatchers(HttpMethod.PUT, "/api/ilanlar/*").hasRole("STUDENT")
            .requestMatchers(HttpMethod.PATCH, "/api/ilanlar/*/durum").hasRole("STUDENT")
            .requestMatchers(HttpMethod.DELETE, "/api/ilanlar/*/favori", "/api/ilanlar/*/yorumlar/*", "/api/ilanlar/*/fotograflar/*").hasRole("STUDENT")
            .requestMatchers(HttpMethod.GET,
                "/api/sohbetler", "/api/sohbetler/*/mesajlar",
                "/api/bildirimler", "/api/bildirimler/okunmamis"
            ).hasRole("STUDENT")
            .requestMatchers(HttpMethod.POST,
                "/api/sohbetler", "/api/sohbetler/*/mesajlar", "/api/sohbetler/*/oku",
                "/api/bildirimler/*/oku", "/api/bildirimler/tumunu-oku"
            ).hasRole("STUDENT")
            .requestMatchers(HttpMethod.PUT,
                "/api/sohbetler/*/sessiz", "/api/bildirimler/tercihler/mesaj"
            ).hasRole("STUDENT")
            .requestMatchers(HttpMethod.GET, "/api/sikayetler").hasAnyRole("STUDENT", "RESTRICTED_STUDENT")
            .requestMatchers(HttpMethod.POST, "/api/sikayetler").hasRole("STUDENT")
            .requestMatchers(HttpMethod.POST, "/api/sikayetler/*/itiraz").hasAnyRole("STUDENT", "RESTRICTED_STUDENT")
            .requestMatchers(HttpMethod.GET, "/api/admin/sikayetler").hasAuthority("ADMIN_PERMISSION_SIKAYET_YONET")
            .requestMatchers(HttpMethod.POST, "/api/admin/sikayetler/*/incele", "/api/admin/sikayetler/*/karar").hasAuthority("ADMIN_PERMISSION_SIKAYET_YONET")
            .requestMatchers(HttpMethod.GET, "/api/admin/itirazlar").hasAuthority("ADMIN_PERMISSION_ITIRAZ_YONET")
            .requestMatchers(HttpMethod.POST, "/api/admin/itirazlar/*/karar").hasAuthority("ADMIN_PERMISSION_ITIRAZ_YONET")
            .requestMatchers(HttpMethod.GET, "/api/takas/teklifler", "/api/reels", "/api/kesfet", "/api/favorilerim/reels", "/api/reels/*/video", "/api/reels/*/yorumlar").hasRole("STUDENT")
            .requestMatchers(HttpMethod.POST, "/api/takas/teklifler", "/api/takas/teklifler/*/kabul", "/api/takas/teklifler/*/reddet", "/api/takas/teklifler/*/iptal", "/api/takas/islemler/*/onay", "/api/reels", "/api/reels/*/favori", "/api/reels/*/yorumlar", "/api/reels/*/goruntule").hasRole("STUDENT")
            .requestMatchers(HttpMethod.PUT, "/api/reels/*/bilgi").hasRole("STUDENT")
            .requestMatchers(HttpMethod.DELETE, "/api/reels/*", "/api/reels/*/favori", "/api/reels/*/yorumlar/*").hasRole("STUDENT")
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
