package br.com.nonetpsp.backend.config.security;

import br.com.nonetpsp.backend.repository.UsuarioRepository;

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

public class SenhaProvisoriaFilter extends OncePerRequestFilter {

    private static final Set<String> CAMINHOS_LIBERADOS = Set.of(
            "/api/auth/eu",
            "/api/auth/senha-provisoria");

    private final UsuarioRepository usuarioRepository;

    public SenhaProvisoriaFilter(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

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
                && senhaProvisoria(autenticacao.getName())) {

            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(
                    "{\"erro\": \"Troque a senha provisória para continuar.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String caminho(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    private boolean senhaProvisoria(String identificador) {
        try {
            return usuarioRepository.existsByIdAndSenhaProvisoriaTrue(
                    Long.valueOf(identificador));
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
