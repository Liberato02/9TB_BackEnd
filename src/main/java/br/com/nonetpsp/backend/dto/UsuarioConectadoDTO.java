package br.com.nonetpsp.backend.dto;

import br.com.nonetpsp.backend.entity.NivelAcesso;
import br.com.nonetpsp.backend.entity.Usuario;

public record UsuarioConectadoDTO(
        Long id,
        String nome,
        String email,
        String nomeUsuario,
        NivelAcesso nivelAcesso,
        boolean senhaProvisoria,
        boolean segundoFatorConfigurado,
        boolean segundoFatorConfirmado) {

    public static UsuarioConectadoDTO de(Usuario usuario, boolean segundoFatorConfirmado) {
        return new UsuarioConectadoDTO(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getNomeUsuario(),
                usuario.getNivelAcesso(),
                usuario.isSenhaProvisoria(),
                usuario.isSegundoFatorConfigurado(),
                segundoFatorConfirmado);
    }
}
