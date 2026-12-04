package br.com.nonetpsp.backend.service;

import br.com.nonetpsp.backend.dto.UsuarioCadastroDTO;
import br.com.nonetpsp.backend.dto.UsuarioEdicaoDTO;
import br.com.nonetpsp.backend.entity.Cargo;
import br.com.nonetpsp.backend.entity.NivelAcesso;
import br.com.nonetpsp.backend.entity.Setor;
import br.com.nonetpsp.backend.entity.Usuario;
import br.com.nonetpsp.backend.repository.CargoRepository;
import br.com.nonetpsp.backend.repository.ComputadorLembradoRepository;
import br.com.nonetpsp.backend.repository.SetorRepository;
import br.com.nonetpsp.backend.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UsuarioServiceTest {

    private UsuarioRepository usuarioRepository;
    private PasswordEncoder passwordEncoder;
    private ComputadorLembradoRepository computadorLembradoRepository;
    private SetorRepository setorRepository;
    private CargoRepository cargoRepository;
    private UsuarioService usuarioService;

    @BeforeEach
    void preparar() {

        usuarioRepository = mock(UsuarioRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        computadorLembradoRepository = mock(ComputadorLembradoRepository.class);
        setorRepository = mock(SetorRepository.class);
        cargoRepository = mock(CargoRepository.class);

        usuarioService = new UsuarioService(
                usuarioRepository,
                passwordEncoder,
                computadorLembradoRepository,
                setorRepository,
                cargoRepository);

        when(cargoRepository.findById(any())).thenAnswer(invocacao -> {
            Long id = invocacao.getArgument(0);
            return id >= 1 && id <= 6
                    ? Optional.of(cargo(id))
                    : Optional.empty();
        });

        when(setorRepository.findAllById(any())).thenAnswer(invocacao -> {
            Iterable<Long> ids = invocacao.getArgument(0);
            return StreamSupport.stream(ids.spliterator(), false)
                    .filter(id -> id >= 1 && id <= 4)
                    .map(this::setor)
                    .toList();
        });

        when(passwordEncoder.encode("senha-bem-longa")).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));
    }

    @Test
    void deveCriarPrimeiroSuperadministrador() {

        Usuario usuario = usuarioService.criarPrimeiroSuperadministrador(
                " Ana Souza ",
                " Ana@Exemplo.com.br ",
                "senha-bem-longa");

        assertEquals("Ana Souza", usuario.getNome());
        assertEquals("ana@exemplo.com.br", usuario.getEmail());
        assertEquals("hash", usuario.getSenhaHash());
        assertEquals(NivelAcesso.SUPERADMINISTRADOR, usuario.getNivelAcesso());
        assertTrue(usuario.isAtivo());
    }

    @Test
    void deveRecusarQuandoJaExisteSuperadministrador() {

        when(usuarioRepository.existsByNivelAcesso(NivelAcesso.SUPERADMINISTRADOR))
                .thenReturn(true);

        assertThrows(IllegalStateException.class, () -> usuarioService
                .criarPrimeiroSuperadministrador(
                        "Ana Souza",
                        "ana@exemplo.com.br",
                        "senha-bem-longa"));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void deveRecusarSenhaCurta() {

        assertThrows(IllegalArgumentException.class, () -> usuarioService
                .criarPrimeiroSuperadministrador(
                        "Ana Souza",
                        "ana@exemplo.com.br",
                        "curta"));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void deveRecusarEmailInvalido() {

        assertThrows(IllegalArgumentException.class, () -> usuarioService
                .criarPrimeiroSuperadministrador(
                        "Ana Souza",
                        "ana.exemplo.com.br",
                        "senha-bem-longa"));
    }

    @Test
    void deveCadastrarUsuario() {

        superadministrador(1L);

        Usuario usuario = usuarioService.cadastrar(1L, new UsuarioCadastroDTO(
                " Bruno Lima ",
                " Bruno@Exemplo.com.br ",
                " bruno.lima ",
                NivelAcesso.FUNCIONARIO,
                2L,
                List.of(1L, 2L, 2L),
                "senha-bem-longa"));

        assertEquals("Bruno Lima", usuario.getNome());
        assertEquals("bruno@exemplo.com.br", usuario.getEmail());
        assertEquals("bruno.lima", usuario.getNomeUsuario());
        assertEquals("hash", usuario.getSenhaHash());
        assertEquals(NivelAcesso.FUNCIONARIO, usuario.getNivelAcesso());
        assertTrue(usuario.isLiberado());
        assertTrue(usuario.isSenhaProvisoria());
        assertEquals(2, usuario.getSetores().size());
        assertEquals(2L, usuario.getCargo().getId());
    }

    @Test
    void deveRecusarFuncionarioSemCargo() {

        superadministrador(1L);

        assertThrows(IllegalArgumentException.class, () -> usuarioService.cadastrar(
                1L, cadastro("bruno@exemplo.com.br", NivelAcesso.FUNCIONARIO, null, List.of(1L))));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void deveRecusarCargoInexistente() {

        superadministrador(1L);

        assertThrows(IllegalArgumentException.class, () -> usuarioService.cadastrar(
                1L, cadastro("bruno@exemplo.com.br", NivelAcesso.FUNCIONARIO, 99L, List.of(1L))));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void deveRecusarFuncionarioSemSetor() {

        superadministrador(1L);

        assertThrows(IllegalArgumentException.class, () -> usuarioService.cadastrar(
                1L, cadastro("bruno@exemplo.com.br", NivelAcesso.FUNCIONARIO, 1L, List.of())));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void deveAceitarSuperadministradorSemSetorESemCargo() {

        superadministrador(1L);

        Usuario usuario = usuarioService.cadastrar(
                1L, cadastro("bruno@exemplo.com.br", NivelAcesso.SUPERADMINISTRADOR, null, null));

        assertTrue(usuario.getSetores().isEmpty());
        assertNull(usuario.getCargo());
    }

    @Test
    void deveRecusarSetorInexistente() {

        superadministrador(1L);

        assertThrows(IllegalArgumentException.class, () -> usuarioService.cadastrar(
                1L, cadastro("bruno@exemplo.com.br", NivelAcesso.FUNCIONARIO, 1L, List.of(1L, 99L))));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void deveTrocarOsSetoresNaEdicao() {

        superadministrador(1L);
        Usuario funcionario = usuario(5L, NivelAcesso.FUNCIONARIO);
        funcionario.getSetores().add(setor(1L));
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(funcionario));

        Usuario editado = usuarioService.editar(1L, 5L, new UsuarioEdicaoDTO(
                "Pessoa 5",
                "pessoa5@exemplo.com.br",
                null,
                NivelAcesso.FUNCIONARIO,
                1L,
                List.of(3L)));

        assertEquals(1, editado.getSetores().size());
        assertEquals(3L, editado.getSetores().iterator().next().getId());
    }

    @Test
    void deveRecusarCadastroPorQuemNaoESuperadministrador() {

        Usuario funcionario = usuario(2L, NivelAcesso.FUNCIONARIO);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(funcionario));

        assertThrows(AccessDeniedException.class, () -> usuarioService.cadastrar(
                2L, cadastro("bruno@exemplo.com.br")));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void deveRecusarEmailRepetidoNoCadastro() {

        superadministrador(1L);
        when(usuarioRepository.findByEmailIgnoreCase("bruno@exemplo.com.br"))
                .thenReturn(Optional.of(usuario(5L, NivelAcesso.FUNCIONARIO)));

        assertThrows(IllegalStateException.class, () -> usuarioService.cadastrar(
                1L, cadastro("bruno@exemplo.com.br")));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void deveRecusarCadastroSemEmailENomeUsuario() {

        superadministrador(1L);

        assertThrows(IllegalArgumentException.class, () -> usuarioService.cadastrar(
                1L, cadastro(" ")));
    }

    @Test
    void deveRecusarMudarOProprioNivel() {

        superadministrador(1L);

        assertThrows(IllegalStateException.class, () -> usuarioService.editar(
                1L, 1L, new UsuarioEdicaoDTO(
                        "Ana Souza",
                        "pessoa1@exemplo.com.br",
                        null,
                        NivelAcesso.FUNCIONARIO,
                        1L,
                        List.of(1L))));
    }

    @Test
    void deveBloquearEDesbloquear() {

        superadministrador(1L);
        Usuario funcionario = usuario(5L, NivelAcesso.FUNCIONARIO);
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(funcionario));

        usuarioService.bloquear(1L, 5L);
        assertTrue(funcionario.isBloqueado());
        assertFalse(funcionario.isLiberado());

        funcionario.setSenhasErradas(3);
        usuarioService.desbloquear(1L, 5L);
        assertTrue(funcionario.isLiberado());
        assertEquals(0, funcionario.getSenhasErradas());
    }

    @Test
    void deveRecusarDesativarAPropriaConta() {

        superadministrador(1L);

        assertThrows(IllegalStateException.class,
                () -> usuarioService.desativar(1L, 1L));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void deveDesativarEReativar() {

        superadministrador(1L);
        Usuario funcionario = usuario(5L, NivelAcesso.FUNCIONARIO);
        funcionario.setBloqueado(true);
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(funcionario));

        usuarioService.desativar(1L, 5L);
        assertFalse(funcionario.isAtivo());
        assertFalse(funcionario.isBloqueado());

        usuarioService.reativar(1L, 5L);
        assertTrue(funcionario.isLiberado());
    }

    @Test
    void deveRedefinirSenhaComoProvisoria() {

        superadministrador(1L);
        Usuario funcionario = usuario(5L, NivelAcesso.FUNCIONARIO);
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(funcionario));

        usuarioService.redefinirSenha(1L, 5L, "senha-bem-longa");

        assertEquals("hash", funcionario.getSenhaHash());
        assertTrue(funcionario.isSenhaProvisoria());
    }

    @Test
    void deveRecusarRedefinirAPropriaSenha() {

        superadministrador(1L);

        assertThrows(IllegalStateException.class,
                () -> usuarioService.redefinirSenha(1L, 1L, "senha-bem-longa"));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void deveTrocarSenhaProvisoria() {

        Usuario funcionario = usuario(5L, NivelAcesso.FUNCIONARIO);
        funcionario.setSenhaHash("hash-provisorio");
        funcionario.setSenhaProvisoria(true);
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(funcionario));

        usuarioService.trocarSenhaProvisoria(5L, "senha-bem-longa");

        assertEquals("hash", funcionario.getSenhaHash());
        assertFalse(funcionario.isSenhaProvisoria());
    }

    @Test
    void deveRecusarTrocaQuandoSenhaNaoEProvisoria() {

        Usuario funcionario = usuario(5L, NivelAcesso.FUNCIONARIO);
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(funcionario));

        assertThrows(IllegalStateException.class,
                () -> usuarioService.trocarSenhaProvisoria(5L, "senha-bem-longa"));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void deveAlterarSenhaComASenhaAtualCerta() {

        Usuario funcionario = usuario(5L, NivelAcesso.FUNCIONARIO);
        funcionario.setSenhaHash("hash-antigo");
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(funcionario));
        when(passwordEncoder.matches("senha-antiga-longa", "hash-antigo")).thenReturn(true);

        usuarioService.alterarSenha(5L, "senha-antiga-longa", "senha-bem-longa");

        assertEquals("hash", funcionario.getSenhaHash());
    }

    @Test
    void deveRecusarAlterarComASenhaAtualErrada() {

        Usuario funcionario = usuario(5L, NivelAcesso.FUNCIONARIO);
        funcionario.setSenhaHash("hash-antigo");
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(funcionario));

        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.alterarSenha(5L, "senha-errada-longa", "senha-bem-longa"));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void deveZerarOSegundoFatorDeOutraPessoa() {

        superadministrador(1L);
        Usuario funcionario = usuario(5L, NivelAcesso.FUNCIONARIO);
        funcionario.setSegredoAutenticador("SEGREDO");
        funcionario.setUltimoPassoAutenticador(10L);
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(funcionario));

        Usuario resultado = usuarioService.zerarSegundoFator(1L, 5L);

        assertFalse(resultado.isSegundoFatorConfigurado());
        assertNull(resultado.getUltimoPassoAutenticador());
        verify(computadorLembradoRepository).deleteByUsuarioId(5L);
    }

    @Test
    void deveRecusarZerarOProprioSegundoFator() {

        superadministrador(1L);

        assertThrows(IllegalStateException.class,
                () -> usuarioService.zerarSegundoFator(1L, 1L));

        verify(computadorLembradoRepository, never()).deleteByUsuarioId(any());
    }

    private void superadministrador(Long id) {
        when(usuarioRepository.findById(id))
                .thenReturn(Optional.of(usuario(id, NivelAcesso.SUPERADMINISTRADOR)));
    }

    private Usuario usuario(Long id, NivelAcesso nivelAcesso) {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", id);
        usuario.setNome("Pessoa " + id);
        usuario.setEmail("pessoa" + id + "@exemplo.com.br");
        usuario.setNivelAcesso(nivelAcesso);
        return usuario;
    }

    private UsuarioCadastroDTO cadastro(String email) {
        return cadastro(email, NivelAcesso.FUNCIONARIO, 1L, List.of(1L));
    }

    private UsuarioCadastroDTO cadastro(
            String email,
            NivelAcesso nivelAcesso,
            Long cargo,
            List<Long> setores) {

        return new UsuarioCadastroDTO(
                "Bruno Lima",
                email,
                null,
                nivelAcesso,
                cargo,
                setores,
                "senha-bem-longa");
    }

    private Cargo cargo(Long id) {
        Cargo cargo = new Cargo();
        ReflectionTestUtils.setField(cargo, "id", id);
        ReflectionTestUtils.setField(cargo, "nome", "Cargo " + id);
        return cargo;
    }

    private Setor setor(Long id) {
        Setor setor = new Setor();
        ReflectionTestUtils.setField(setor, "id", id);
        ReflectionTestUtils.setField(setor, "nome", "Setor " + id);
        return setor;
    }
}
