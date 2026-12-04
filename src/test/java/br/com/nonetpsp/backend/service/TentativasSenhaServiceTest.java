package br.com.nonetpsp.backend.service;

import br.com.nonetpsp.backend.entity.NivelAcesso;
import br.com.nonetpsp.backend.entity.Usuario;
import br.com.nonetpsp.backend.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TentativasSenhaServiceTest {

    private UsuarioRepository usuarioRepository;
    private TentativasSenhaService service;
    private Usuario usuario;

    @BeforeEach
    void preparar() {

        usuarioRepository = mock(UsuarioRepository.class);
        service = new TentativasSenhaService(usuarioRepository);

        usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 5L);
        usuario.setNomeUsuario("bruno");
        usuario.setNivelAcesso(NivelAcesso.FUNCIONARIO);

        when(usuarioRepository.buscarPorIdentificador("bruno"))
                .thenReturn(Optional.of(usuario));
    }

    @Test
    void deveAvisarUsuarioNaoEncontradoSemLimite() {

        for (int i = 0; i < 10; i++) {
            TentativasSenhaService.SenhaErrada resultado =
                    service.registrarSenhaErrada("ninguem");

            assertFalse(resultado.contaBloqueada());
            assertEquals("Usuário não encontrado.", resultado.mensagem());
        }

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void deveContarErrosEBloquearNaQuintaSenhaErrada() {

        assertEquals("Senha incorreta.", service.registrarSenhaErrada(" bruno ").mensagem());
        assertEquals("Senha incorreta.", service.registrarSenhaErrada("bruno").mensagem());
        assertEquals("Senha incorreta. Restam 2 tentativas.",
                service.registrarSenhaErrada("bruno").mensagem());
        assertEquals("Senha incorreta. Resta 1 tentativa.",
                service.registrarSenhaErrada("bruno").mensagem());
        assertFalse(usuario.isBloqueado());

        assertTrue(service.registrarSenhaErrada("bruno").contaBloqueada());
        assertTrue(usuario.isBloqueado());
        assertEquals(0, usuario.getSenhasErradas());
    }

    @Test
    void naoDeveBloquearSuperadministrador() {

        usuario.setNivelAcesso(NivelAcesso.SUPERADMINISTRADOR);

        for (int i = 0; i < 10; i++) {
            TentativasSenhaService.SenhaErrada resultado =
                    service.registrarSenhaErrada("bruno");

            assertFalse(resultado.contaBloqueada());
            assertEquals("Senha incorreta.", resultado.mensagem());
        }

        assertFalse(usuario.isBloqueado());
        assertEquals(0, usuario.getSenhasErradas());
    }

    @Test
    void naoDeveContarContaJaBloqueada() {

        usuario.setBloqueado(true);

        TentativasSenhaService.SenhaErrada resultado =
                service.registrarSenhaErrada("bruno");

        assertFalse(resultado.contaBloqueada());
        assertEquals("Senha incorreta.", resultado.mensagem());
        assertEquals(0, usuario.getSenhasErradas());
    }

    @Test
    void deveZerarContagem() {

        service.zerar(5L);

        verify(usuarioRepository).zerarSenhasErradas(5L);
    }
}
