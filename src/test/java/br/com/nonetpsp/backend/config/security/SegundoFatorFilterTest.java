package br.com.nonetpsp.backend.config.security;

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

class SegundoFatorFilterTest {

    private SegundoFatorFilter filtro;
    private FilterChain cadeia;
    private MockHttpServletResponse resposta;

    @BeforeEach
    void preparar() {

        filtro = new SegundoFatorFilter();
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
    void deveBarrarSemCodigoConfirmado() throws Exception {

        MockHttpServletRequest requisicao =
                new MockHttpServletRequest("GET", "/api/campanhas");

        filtro.doFilter(requisicao, resposta, cadeia);

        verify(cadeia, never()).doFilter(any(), any());
        assertEquals(403, resposta.getStatus());
        assertTrue(resposta.getContentAsString().contains("autenticador"));
    }

    @Test
    void deveBarrarConfirmacaoDeOutraPessoa() throws Exception {

        MockHttpServletRequest requisicao =
                new MockHttpServletRequest("GET", "/api/campanhas");
        requisicao.getSession().setAttribute(SegundoFatorSessao.CONFIRMADO, 8L);

        filtro.doFilter(requisicao, resposta, cadeia);

        verify(cadeia, never()).doFilter(any(), any());
        assertEquals(403, resposta.getStatus());
    }

    @Test
    void deveLiberarAConfirmacaoDoCodigo() throws Exception {

        MockHttpServletRequest requisicao =
                new MockHttpServletRequest("POST", "/api/auth/segundo-fator/confirmar");

        filtro.doFilter(requisicao, resposta, cadeia);

        verify(cadeia).doFilter(requisicao, resposta);
    }

    @Test
    void deveSeguirComCodigoConfirmado() throws Exception {

        MockHttpServletRequest requisicao =
                new MockHttpServletRequest("GET", "/api/campanhas");
        requisicao.getSession().setAttribute(SegundoFatorSessao.CONFIRMADO, 7L);

        filtro.doFilter(requisicao, resposta, cadeia);

        verify(cadeia).doFilter(requisicao, resposta);
    }
}
