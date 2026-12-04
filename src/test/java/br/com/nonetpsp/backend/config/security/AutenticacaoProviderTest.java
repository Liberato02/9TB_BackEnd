package br.com.nonetpsp.backend.config.security;

import br.com.nonetpsp.backend.entity.NivelAcesso;
import br.com.nonetpsp.backend.entity.Usuario;
import br.com.nonetpsp.backend.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AutenticacaoProviderTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private Usuario usuario;
    private AuthenticationProvider provider;

    @BeforeEach
    void preparar() {

        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);

        provider = new SecurityConfig().authenticationProvider(
                new UsuarioDetailsService(usuarioRepository),
                passwordEncoder);

        usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 5L);
        usuario.setNome("Bruno Lima");
        usuario.setNomeUsuario("bruno");
        usuario.setSenhaHash(passwordEncoder.encode("senha-bem-longa"));
        usuario.setNivelAcesso(NivelAcesso.FUNCIONARIO);

        when(usuarioRepository.buscarPorIdentificador("bruno"))
                .thenReturn(Optional.of(usuario));
    }

    @Test
    void deveAvisarContaBloqueadaComSenhaCerta() {

        usuario.setBloqueado(true);

        assertThrows(LockedException.class,
                () -> provider.authenticate(entrada("senha-bem-longa")));
    }

    @Test
    void deveAvisarContaDesativadaComSenhaCerta() {

        usuario.setAtivo(false);

        assertThrows(DisabledException.class,
                () -> provider.authenticate(entrada("senha-bem-longa")));
    }

    @Test
    void deveEsconderSituacaoDaContaComSenhaErrada() {

        usuario.setBloqueado(true);

        assertThrows(BadCredentialsException.class,
                () -> provider.authenticate(entrada("senha-errada")));
    }

    @Test
    void deveAvisarUsuarioNaoEncontrado() {

        assertThrows(UsernameNotFoundException.class,
                () -> provider.authenticate(
                        UsernamePasswordAuthenticationToken.unauthenticated("ninguem", "senha")));
    }

    private UsernamePasswordAuthenticationToken entrada(String senha) {
        return UsernamePasswordAuthenticationToken.unauthenticated("bruno", senha);
    }
}
