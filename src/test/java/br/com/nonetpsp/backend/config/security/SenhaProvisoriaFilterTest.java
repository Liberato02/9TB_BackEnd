package br.com.nonetpsp.backend.config.security;

import br.com.nonetpsp.backend.repository.UsuarioRepository;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SenhaProvisoriaFilterTest {

    private UsuarioRepository usuarioRepository;
    private SenhaProvisoriaFilter filtro;
    private FilterChain cadeia;
    private MockHttpServletResponse resposta;

    @BeforeEach
    void preparar() {

        usuarioRepository = mock(UsuarioRepository.class);
        filtro = new SenhaProvisoriaFilter(usuarioRepository);
        cadeia = mock(FilterChain.class);
        resposta = new MockHttpServletResponse();

        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        "7", null, List.of()));
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deveBarrarOutrasRotasComSenhaProvisoria() throws Exception {

        when(usuarioRepository.existsByIdAndSenhaProvisoriaTrue(7L)).thenReturn(true);
        MockHttpServletRequest requisicao =
                new MockHttpServletRequest("GET", "/api/campanhas");

        filtro.doFilter(requisicao, resposta, cadeia);

        verify(cadeia, never()).doFilter(any(), any());
        assertEquals(403, resposta.getStatus());
        assertTrue(resposta.getContentAsString().contains("senha provisória"));
    }

    @Test
    void deveLiberarATrocaDeSenhaProvisoria() throws Exception {

        when(usuarioRepository.existsByIdAndSenhaProvisoriaTrue(7L)).thenReturn(true);
        MockHttpServletRequest requisicao =
                new MockHttpServletRequest("POST", "/api/auth/senha-provisoria");

        filtro.doFilter(requisicao, resposta, cadeia);

        verify(cadeia).doFilter(requisicao, resposta);
    }

    @Test
    void deveSeguirQuandoSenhaNaoEProvisoria() throws Exception {

        when(usuarioRepository.existsByIdAndSenhaProvisoriaTrue(7L)).thenReturn(false);
        MockHttpServletRequest requisicao =
                new MockHttpServletRequest("GET", "/api/campanhas");

        filtro.doFilter(requisicao, resposta, cadeia);

        verify(cadeia).doFilter(requisicao, resposta);
    }
}
