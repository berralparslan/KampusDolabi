package com.kampusdolabi.server.security;

import com.kampusdolabi.server.service.OturumService;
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
import java.util.List;

public class OturumAuthenticationFilter
        extends OncePerRequestFilter {

    private final OturumService oturumService;

    public OturumAuthenticationFilter(
            OturumService oturumService) {

        this.oturumService = oturumService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header != null
                && header.startsWith("Bearer ")) {

            String token = header.substring(7);

            OturumResponse oturum =
                    oturumService.oturumDogrula(token);

            if (oturum != null) {

                String yetki;

                if ("SUPER_ADMIN".equals(oturum.rol())) {

                    yetki = "ROLE_SUPER_ADMIN";

                } else if ("ADMIN".equals(oturum.rol())) {

                    yetki = "ROLE_ADMIN";

                } else if (oturum.emailDogrulandi()
                        && "AKTIF".equals(
                            oturum.hesapDurumu())) {

                    yetki = "ROLE_STUDENT";

                } else {

                    yetki = "ROLE_LIMITED_STUDENT";
                }

                var authentication =
                    new UsernamePasswordAuthenticationToken(
                        oturum,
                        null,
                        List.of(
                            new SimpleGrantedAuthority(yetki)
                        )
                    );

                var context =
                    SecurityContextHolder.createEmptyContext();

                context.setAuthentication(authentication);

                SecurityContextHolder.setContext(context);
            }
        }

        filterChain.doFilter(request, response);
    }
}