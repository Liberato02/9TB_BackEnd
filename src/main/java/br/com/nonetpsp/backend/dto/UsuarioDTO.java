package br.com.nonetpsp.backend.dto;

import br.com.nonetpsp.backend.entity.NivelAcesso;
import br.com.nonetpsp.backend.entity.Usuario;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public record UsuarioDTO(
        Long id,
        String nome,
        String email,
        String nomeUsuario,
        NivelAcesso nivelAcesso,
        CargoDTO cargo,
        List<SetorDTO> setores,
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
                usuario.getCargo() == null ? null : CargoDTO.de(usuario.getCargo()),
                usuario.getSetores()
                        .stream()
                        .map(SetorDTO::de)
                        .sorted(Comparator.comparing(SetorDTO::id))
                        .toList(),
                situacao,
                usuario.isSenhaProvisoria(),
                usuario.isSegundoFatorConfigurado(),
                usuario.getDataCriacao());
    }
}
