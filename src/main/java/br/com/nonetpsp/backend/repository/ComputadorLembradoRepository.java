package br.com.nonetpsp.backend.repository;

import br.com.nonetpsp.backend.entity.ComputadorLembrado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface ComputadorLembradoRepository
        extends JpaRepository<ComputadorLembrado, Long> {

    boolean existsByUsuarioIdAndTokenHashAndExpiraEmAfter(
            Long usuarioId, String tokenHash, LocalDateTime agora);

    void deleteByUsuarioId(Long usuarioId);

    void deleteByExpiraEmBefore(LocalDateTime agora);
}
