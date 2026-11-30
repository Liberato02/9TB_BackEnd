package br.com.nonetpsp.backend.dto;

import br.com.nonetpsp.backend.entity.NivelAcesso;

public record UsuarioCadastroDTO(
        String nome,
        String email,
        String nomeUsuario,
        NivelAcesso nivelAcesso,
        String senha) {
}
