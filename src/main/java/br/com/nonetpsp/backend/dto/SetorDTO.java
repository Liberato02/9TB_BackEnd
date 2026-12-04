package br.com.nonetpsp.backend.dto;

import br.com.nonetpsp.backend.entity.Setor;

public record SetorDTO(
        Long id,
        String nome) {

    public static SetorDTO de(Setor setor) {
        return new SetorDTO(setor.getId(), setor.getNome());
    }
}
