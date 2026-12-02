package br.com.nonetpsp.backend.config.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

public class SegundoFatorFilter extends OncePerRequestFilter {

    private static final Set<String> CAMINHOS_LIBERADOS = Set.of(
            "/api/auth/eu",
            "/api/auth/senha-provisoria",
            "/api/auth/segundo-fator/configurar",
            "/api/auth/segundo-fator/confirmar");

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        Authentication autenticacao =
                SecurityContextHolder.getContext().getAuthentication();

        if (autenticacao != null
                && autenticacao.isAuthenticated()
                && !(autenticacao instanceof AnonymousAuthenticationToken)
                && !CAMINHOS_LIBERADOS.contains(caminho(request))
                && !SegundoFatorSessao.confirmado(request, autenticacao.getName())) {

            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(
                    "{\"erro\": \"Confirme o código do autenticador para continuar.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String caminho(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }
}
