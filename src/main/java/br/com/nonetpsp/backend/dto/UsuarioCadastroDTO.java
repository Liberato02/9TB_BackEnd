package br.com.nonetpsp.backend.dto;

import br.com.nonetpsp.backend.entity.NivelAcesso;

import java.util.List;

public record UsuarioCadastroDTO(
        String nome,
        String email,
        String nomeUsuario,
        NivelAcesso nivelAcesso,
        List<Long> setores,
        String senha) {
}
