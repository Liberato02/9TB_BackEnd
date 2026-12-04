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

import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

@Service
public class UsuarioService {

    private static final int TAMANHO_MINIMO_SENHA = 12;
    private static final int TAMANHO_MAXIMO_SENHA = 72;
    private static final int TAMANHO_MAXIMO_NOME = 150;
    private static final int TAMANHO_MAXIMO_EMAIL = 254;
    private static final int TAMANHO_MAXIMO_NOME_USUARIO = 50;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ComputadorLembradoRepository computadorLembradoRepository;
    private final SetorRepository setorRepository;
    private final CargoRepository cargoRepository;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            ComputadorLembradoRepository computadorLembradoRepository,
            SetorRepository setorRepository,
            CargoRepository cargoRepository) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.computadorLembradoRepository = computadorLembradoRepository;
        this.setorRepository = setorRepository;
        this.cargoRepository = cargoRepository;
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> buscarAtivoPorId(Long id) {
        return usuarioRepository.findById(id)
                .filter(Usuario::isLiberado);
    }

    @Transactional
    public Usuario criarPrimeiroSuperadministrador(
            String nome,
            String email,
            String senha) {

        String nomeLimpo = limparNome(nome);
        String emailLimpo = limparEmail(email);

        if (emailLimpo == null) {
            throw new IllegalArgumentException(
                    "Informe um e-mail válido.");
        }

        validarSenha(senha);

        if (usuarioRepository.existsByNivelAcesso(NivelAcesso.SUPERADMINISTRADOR)) {
            throw new IllegalStateException(
                    "Já existe um superadministrador.");
        }

        if (usuarioRepository.existsByEmailIgnoreCase(emailLimpo)) {
            throw new IllegalStateException(
                    "Já existe um usuário com este e-mail.");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(nomeLimpo);
        usuario.setEmail(emailLimpo);
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        usuario.setNivelAcesso(NivelAcesso.SUPERADMINISTRADOR);
        usuario.setAtivo(true);

        return usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar(Long idOperador) {
        exigirSuperadministrador(idOperador);
        return usuarioRepository.findAll(Sort.by("nome"));
    }

    @Transactional(readOnly = true)
    public List<Setor> listarSetores(Long idOperador) {
        exigirSuperadministrador(idOperador);
        return setorRepository.findAll(Sort.by("id"));
    }

    @Transactional(readOnly = true)
    public List<Cargo> listarCargos(Long idOperador) {
        exigirSuperadministrador(idOperador);
        return cargoRepository.findAll(Sort.by("id"));
    }

    @Transactional
    public Usuario cadastrar(Long idOperador, UsuarioCadastroDTO dados) {
        exigirSuperadministrador(idOperador);

        Usuario usuario = new Usuario();
        preencher(
                usuario,
                dados.nome(),
                dados.email(),
                dados.nomeUsuario(),
                dados.nivelAcesso(),
                dados.cargo(),
                dados.setores());

        validarSenha(dados.senha());
        usuario.setSenhaHash(passwordEncoder.encode(dados.senha()));
        usuario.setSenhaProvisoria(true);
        usuario.setAtivo(true);

        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario editar(Long idOperador, Long id, UsuarioEdicaoDTO dados) {
        exigirSuperadministrador(idOperador);
        Usuario usuario = buscar(id);

        if (usuario.getId().equals(idOperador)
                && dados.nivelAcesso() != usuario.getNivelAcesso()) {
            throw new IllegalStateException(
                    "Você não pode mudar o próprio nível de acesso.");
        }

        preencher(
                usuario,
                dados.nome(),
                dados.email(),
                dados.nomeUsuario(),
                dados.nivelAcesso(),
                dados.cargo(),
                dados.setores());

        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario bloquear(Long idOperador, Long id) {
        exigirSuperadministrador(idOperador);
        Usuario usuario = buscar(id);
        recusarPropriaConta(usuario, idOperador,
                "Você não pode bloquear a própria conta.");

        if (!usuario.isLiberado()) {
            throw new IllegalStateException(
                    "Só é possível bloquear uma conta ativa.");
        }

        usuario.setBloqueado(true);
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario desbloquear(Long idOperador, Long id) {
        exigirSuperadministrador(idOperador);
        Usuario usuario = buscar(id);

        if (!usuario.isAtivo() || !usuario.isBloqueado()) {
            throw new IllegalStateException(
                    "Esta conta não está bloqueada.");
        }

        usuario.setBloqueado(false);
        usuario.setSenhasErradas(0);
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario desativar(Long idOperador, Long id) {
        exigirSuperadministrador(idOperador);
        Usuario usuario = buscar(id);
        recusarPropriaConta(usuario, idOperador,
                "Você não pode desativar a própria conta.");

        if (!usuario.isAtivo()) {
            throw new IllegalStateException(
                    "Esta conta já está inativa.");
        }

        usuario.setAtivo(false);
        usuario.setBloqueado(false);
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario reativar(Long idOperador, Long id) {
        exigirSuperadministrador(idOperador);
        Usuario usuario = buscar(id);

        if (usuario.isAtivo()) {
            throw new IllegalStateException(
                    "Esta conta já está ativa.");
        }

        usuario.setAtivo(true);
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario redefinirSenha(Long idOperador, Long id, String senha) {
        exigirSuperadministrador(idOperador);
        Usuario usuario = buscar(id);
        recusarPropriaConta(usuario, idOperador,
                "Para trocar a própria senha, use Alterar senha.");

        validarSenha(senha);
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        usuario.setSenhaProvisoria(true);
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario zerarSegundoFator(Long idOperador, Long id) {
        exigirSuperadministrador(idOperador);
        Usuario usuario = buscar(id);
        recusarPropriaConta(usuario, idOperador,
                "Você não pode zerar o seu próprio segundo fator.");

        usuario.setSegredoAutenticador(null);
        usuario.setUltimoPassoAutenticador(null);
        computadorLembradoRepository.deleteByUsuarioId(id);
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public void trocarSenhaProvisoria(Long id, String novaSenha) {
        Usuario usuario = buscar(id);

        if (!usuario.isSenhaProvisoria()) {
            throw new IllegalStateException(
                    "Sua senha não é provisória.");
        }

        gravarNovaSenha(usuario, novaSenha,
                "A nova senha precisa ser diferente da provisória.");
    }

    @Transactional
    public void alterarSenha(Long id, String senhaAtual, String novaSenha) {
        Usuario usuario = buscar(id);

        if (senhaAtual == null
                || !passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
            throw new IllegalArgumentException(
                    "A senha atual está incorreta.");
        }

        gravarNovaSenha(usuario, novaSenha,
                "A nova senha precisa ser diferente da atual.");
    }

    private void gravarNovaSenha(Usuario usuario, String novaSenha, String mensagemRepetida) {
        validarSenha(novaSenha);

        if (passwordEncoder.matches(novaSenha, usuario.getSenhaHash())) {
            throw new IllegalArgumentException(mensagemRepetida);
        }

        usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
        usuario.setSenhaProvisoria(false);
        usuarioRepository.save(usuario);
    }

    private void exigirSuperadministrador(Long idOperador) {
        usuarioRepository.findById(idOperador)
                .filter(Usuario::isLiberado)
                .filter(operador -> operador.getNivelAcesso() == NivelAcesso.SUPERADMINISTRADOR)
                .orElseThrow(() -> new AccessDeniedException(
                        "Acesso restrito ao superadministrador."));
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException(
                        "Usuário não encontrado."));
    }

    private void recusarPropriaConta(Usuario usuario, Long idOperador, String mensagem) {
        if (usuario.getId().equals(idOperador)) {
            throw new IllegalStateException(mensagem);
        }
    }

    private void preencher(
            Usuario usuario,
            String nome,
            String email,
            String nomeUsuario,
            NivelAcesso nivelAcesso,
            Long idCargo,
            List<Long> idsSetores) {

        String nomeLimpo = limparNome(nome);
        String emailLimpo = limparEmail(email);
        String nomeUsuarioLimpo = limparNomeUsuario(nomeUsuario);

        if (emailLimpo == null && nomeUsuarioLimpo == null) {
            throw new IllegalArgumentException(
                    "Informe o e-mail ou o nome de usuário.");
        }

        if (nivelAcesso == null) {
            throw new IllegalArgumentException(
                    "Escolha o nível de acesso.");
        }

        Cargo cargo = buscarCargo(idCargo);

        if (nivelAcesso == NivelAcesso.FUNCIONARIO && cargo == null) {
            throw new IllegalArgumentException(
                    "Escolha o cargo.");
        }

        Set<Setor> setores = buscarSetores(idsSetores);

        if (nivelAcesso == NivelAcesso.FUNCIONARIO && setores.isEmpty()) {
            throw new IllegalArgumentException(
                    "Escolha pelo menos um setor.");
        }

        if (emailLimpo != null && pertenceAOutro(
                usuarioRepository.findByEmailIgnoreCase(emailLimpo), usuario)) {
            throw new IllegalStateException(
                    "Já existe um usuário com este e-mail.");
        }

        if (nomeUsuarioLimpo != null && pertenceAOutro(
                usuarioRepository.findByNomeUsuarioIgnoreCase(nomeUsuarioLimpo), usuario)) {
            throw new IllegalStateException(
                    "Já existe um usuário com este nome de usuário.");
        }

        usuario.setNome(nomeLimpo);
        usuario.setEmail(emailLimpo);
        usuario.setNomeUsuario(nomeUsuarioLimpo);
        usuario.setNivelAcesso(nivelAcesso);
        usuario.setCargo(cargo);
        usuario.setSetores(setores);
    }

    private Cargo buscarCargo(Long idCargo) {
        if (idCargo == null) {
            return null;
        }

        return cargoRepository.findById(idCargo)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cargo inválido."));
    }

    private Set<Setor> buscarSetores(List<Long> idsSetores) {
        if (idsSetores == null || idsSetores.isEmpty()) {
            return new HashSet<>();
        }

        Set<Long> idsUnicos = new HashSet<>(idsSetores);

        if (idsUnicos.contains(null)) {
            throw new IllegalArgumentException("Setor inválido.");
        }

        List<Setor> setores = setorRepository.findAllById(idsUnicos);

        if (setores.size() != idsUnicos.size()) {
            throw new IllegalArgumentException("Setor inválido.");
        }

        return new HashSet<>(setores);
    }

    private boolean pertenceAOutro(Optional<Usuario> encontrado, Usuario usuario) {
        return encontrado
                .filter(outro -> !outro.getId().equals(usuario.getId()))
                .isPresent();
    }

    private String limparNome(String nome) {
        String nomeLimpo = nome == null ? "" : nome.trim();

        if (nomeLimpo.isEmpty() || nomeLimpo.length() > TAMANHO_MAXIMO_NOME) {
            throw new IllegalArgumentException(
                    "Informe o nome com até 150 caracteres.");
        }

        return nomeLimpo;
    }

    private String limparEmail(String email) {
        String emailLimpo = email == null
                ? ""
                : email.trim().toLowerCase(Locale.ROOT);

        if (emailLimpo.isEmpty()) {
            return null;
        }

        if (emailLimpo.length() > TAMANHO_MAXIMO_EMAIL
                || !emailLimpo.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException(
                    "Informe um e-mail válido.");
        }

        return emailLimpo;
    }

    private String limparNomeUsuario(String nomeUsuario) {
        String nomeUsuarioLimpo = nomeUsuario == null ? "" : nomeUsuario.trim();

        if (nomeUsuarioLimpo.isEmpty()) {
            return null;
        }

        if (nomeUsuarioLimpo.length() > TAMANHO_MAXIMO_NOME_USUARIO
                || !nomeUsuarioLimpo.matches("[^@\\s]+")) {
            throw new IllegalArgumentException(
                    "O nome de usuário deve ter até 50 caracteres, sem @ e sem espaços.");
        }

        return nomeUsuarioLimpo;
    }

    private void validarSenha(String senha) {
        if (senha == null
                || senha.length() < TAMANHO_MINIMO_SENHA
                || senha.getBytes(StandardCharsets.UTF_8).length > TAMANHO_MAXIMO_SENHA) {
            throw new IllegalArgumentException(
                    "A senha precisa ter de 12 a 72 caracteres.");
        }
    }
}
