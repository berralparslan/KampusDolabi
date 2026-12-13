package com.kampusdolabi.server.security;

import com.kampusdolabi.server.service.OturumService;
import com.kampusdolabi.server.service.AdminYetkiService;
import com.kampusdolabi.server.dto.response.OturumResponse;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class OturumAuthenticationFilter
        extends OncePerRequestFilter {

    private final OturumService oturumService;
    private final AdminYetkiService adminYetkiService;

    public OturumAuthenticationFilter(
            OturumService oturumService,
            AdminYetkiService adminYetkiService) {

        this.oturumService = oturumService;
        this.adminYetkiService = adminYetkiService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {

            String token = header.substring(7);

            OturumResponse oturum =
                    oturumService.oturumDogrula(token);

            if (oturum != null) {

                List<SimpleGrantedAuthority> yetkiler =
                        new ArrayList<>();

                if ("ADMIN".equals(oturum.rol())
                        || "SUPER_ADMIN".equals(oturum.rol())) {

                    yetkiler.add(
                        new SimpleGrantedAuthority(
                            "ROLE_" + oturum.rol()
                        )
                    );

                    var adminYetkileri =
                        adminYetkiService.yetkileriGetir(
                            oturum.kullaniciId(),
                            oturum.rol()
                        );

                    for (Integer yetkiId : adminYetkileri) {

                        yetkiler.add(
                            new SimpleGrantedAuthority(
                                "ADMIN_PERMISSION_" + yetkiId
                            )
                        );
                    }

                var yetkiKodlari =
                        adminYetkiService.yetkiKodlariniGetir(
                            oturum.kullaniciId(),
                            oturum.rol()
                        );

                    for (String yetkiKodu : yetkiKodlari) {

                        yetkiler.add(
                            new SimpleGrantedAuthority(
                                "ADMIN_PERMISSION_" + yetkiKodu
                            )
                        );
                    }

                } else if ("STUDENT".equals(oturum.rol())) {

                    if (!oturum.emailDogrulandi()) {

                        yetkiler.add(
                            new SimpleGrantedAuthority(
                                "ROLE_UNVERIFIED_STUDENT"
                            )
                        );

                    } else if ("KISITLI".equals(
                            oturum.hesapDurumu())) {

                        yetkiler.add(
                            new SimpleGrantedAuthority(
                                "ROLE_RESTRICTED_STUDENT"
                            )
                        );

                    } else if ("AKTIF".equals(
                            oturum.hesapDurumu())) {

                        yetkiler.add(
                            new SimpleGrantedAuthority(
                                "ROLE_STUDENT"
                            )
                        );
                    }
                }

                if (!yetkiler.isEmpty()) {

                    var authentication =
                        new UsernamePasswordAuthenticationToken(
                            oturum,
                            null,
                            yetkiler
                        );

                    var context =
                        SecurityContextHolder.createEmptyContext();

                    context.setAuthentication(authentication);

                    SecurityContextHolder.setContext(context);
                }
            }
        }

        filterChain.doFilter(request, response);
    }
}