package br.com.nonetpsp.backend.dto;

import br.com.nonetpsp.backend.entity.NivelAcesso;

public record UsuarioEdicaoDTO(
        String nome,
        String email,
        String nomeUsuario,
        NivelAcesso nivelAcesso) {
}
