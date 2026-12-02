package br.com.nonetpsp.backend.dto;

import br.com.nonetpsp.backend.entity.NivelAcesso;
import br.com.nonetpsp.backend.entity.Usuario;

import java.time.LocalDateTime;

public record UsuarioDTO(
        Long id,
        String nome,
        String email,
        String nomeUsuario,
        NivelAcesso nivelAcesso,
        String situacao,
        boolean senhaProvisoria,
        boolean segundoFatorConfigurado,
        LocalDateTime dataCriacao) {

    public static UsuarioDTO de(Usuario usuario) {
        String situacao = !usuario.isAtivo()
                ? "INATIVO"
                : usuario.isBloqueado() ? "BLOQUEADO" : "ATIVO";

        return new UsuarioDTO(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getNomeUsuario(),
                usuario.getNivelAcesso(),
                situacao,
                usuario.isSenhaProvisoria(),
                usuario.isSegundoFatorConfigurado(),
                usuario.getDataCriacao());
    }
}
