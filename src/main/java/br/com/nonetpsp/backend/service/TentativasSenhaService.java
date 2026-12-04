package br.com.nonetpsp.backend.service;

import br.com.nonetpsp.backend.entity.NivelAcesso;
import br.com.nonetpsp.backend.entity.Usuario;
import br.com.nonetpsp.backend.repository.UsuarioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class TentativasSenhaService {

    public static final int LIMITE = 5;
    public static final int AVISAR_A_PARTIR_DE = 3;

    public record SenhaErrada(boolean contaBloqueada, String mensagem) {
    }

    private final UsuarioRepository usuarioRepository;

    public TentativasSenhaService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public SenhaErrada registrarSenhaErrada(String identificador) {

        String identificadorLimpo = identificador == null
                ? ""
                : identificador.trim();

        Optional<Usuario> encontrado =
                usuarioRepository.buscarPorIdentificador(identificadorLimpo);

        if (encontrado.isEmpty()) {
            return new SenhaErrada(false, "Usuário não encontrado.");
        }

        Usuario usuario = encontrado.get();

        if (!usuario.isLiberado()
                || usuario.getNivelAcesso() == NivelAcesso.SUPERADMINISTRADOR) {
            return new SenhaErrada(false, "Senha incorreta.");
        }

        int erros = usuario.getSenhasErradas() + 1;

        if (erros >= LIMITE) {
            usuario.setSenhasErradas(0);
            usuario.setBloqueado(true);
            usuarioRepository.save(usuario);
            return new SenhaErrada(true, null);
        }

        usuario.setSenhasErradas(erros);
        usuarioRepository.save(usuario);

        if (erros < AVISAR_A_PARTIR_DE) {
            return new SenhaErrada(false, "Senha incorreta.");
        }

        int restantes = LIMITE - erros;

        return new SenhaErrada(false, restantes == 1
                ? "Senha incorreta. Resta 1 tentativa."
                : "Senha incorreta. Restam " + restantes + " tentativas.");
    }

    @Transactional
    public void zerar(Long id) {
        usuarioRepository.zerarSenhasErradas(id);
    }
}
