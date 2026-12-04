package br.com.nonetpsp.backend.dto;

import br.com.nonetpsp.backend.entity.Cargo;

public record CargoDTO(
        Long id,
        String nome) {

    public static CargoDTO de(Cargo cargo) {
        return new CargoDTO(cargo.getId(), cargo.getNome());
    }
}
