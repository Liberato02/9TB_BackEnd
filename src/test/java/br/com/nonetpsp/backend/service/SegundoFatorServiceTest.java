package br.com.nonetpsp.backend.service;

import br.com.nonetpsp.backend.entity.ComputadorLembrado;
import br.com.nonetpsp.backend.entity.Usuario;
import br.com.nonetpsp.backend.repository.ComputadorLembradoRepository;
import br.com.nonetpsp.backend.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class SegundoFatorServiceTest {

    private UsuarioRepository usuarioRepository;
    private ComputadorLembradoRepository computadorLembradoRepository;
    private SegundoFatorService segundoFatorService;
    private Usuario usuario;
    private String segredo;

    @BeforeEach
    void preparar() {

        usuarioRepository = mock(UsuarioRepository.class);
        computadorLembradoRepository = mock(ComputadorLembradoRepository.class);
        segundoFatorService = new SegundoFatorService(
                usuarioRepository, computadorLembradoRepository);

        usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 7L);
        usuario.setEmail("pessoa@exemplo.com.br");
        segredo = CodigoAutenticador.gerarSegredo();

        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));
    }

    @Test
    void deveConfigurarComOCodigoCerto() {

        segundoFatorService.configurar(7L, segredo, codigoAtual(segredo));

        assertEquals(segredo, usuario.getSegredoAutenticador());
        assertNotNull(usuario.getUltimoPassoAutenticador());
    }

    @Test
    void deveRecusarConfigurarComCodigoErrado() {

        String errado = codigoAtual(segredo).equals("000000") ? "111111" : "000000";

        assertThrows(IllegalArgumentException.class,
                () -> segundoFatorService.configurar(7L, segredo, errado));

        assertFalse(usuario.isSegundoFatorConfigurado());
    }

    @Test
    void deveRecusarConfigurarDuasVezes() {

        usuario.setSegredoAutenticador(segredo);

        assertThrows(IllegalStateException.class,
                () -> segundoFatorService.configurar(7L, segredo, codigoAtual(segredo)));
    }

    @Test
    void deveRecusarCodigoJaUsado() {

        usuario.setSegredoAutenticador(segredo);
        String codigo = codigoAtual(segredo);

        segundoFatorService.conferir(7L, codigo);

        assertThrows(IllegalArgumentException.class,
                () -> segundoFatorService.conferir(7L, codigo));
    }

    @Test
    void deveMontarOEnderecoDoQrCode() {

        String endereco = segundoFatorService.endereco(7L, segredo);

        assertTrue(endereco.startsWith("otpauth://totp/%C3%81RIA:pessoa%40exemplo.com.br?secret="));
        assertTrue(endereco.contains(segredo));
    }

    @Test
    void deveLembrarComputadorPorSeteDias() {

        usuario.setSegredoAutenticador(segredo);

        String token = segundoFatorService.lembrarComputador(7L);

        verify(computadorLembradoRepository).save(argThat((ComputadorLembrado computador) ->
                computador.getUsuarioId().equals(7L)
                        && !computador.getTokenHash().equals(token)
                        && computador.getExpiraEm().isAfter(LocalDateTime.now().plusDays(6))));

        when(computadorLembradoRepository.existsByUsuarioIdAndTokenHashAndExpiraEmAfter(
                eq(7L), anyString(), any(LocalDateTime.class))).thenReturn(true);

        assertTrue(segundoFatorService.computadorLembrado(7L, token));
        assertFalse(segundoFatorService.computadorLembrado(7L, null));
    }

    private String codigoAtual(String segredo) {
        return CodigoAutenticador.codigoDoPasso(segredo, System.currentTimeMillis() / 1000 / 30);
    }
}
