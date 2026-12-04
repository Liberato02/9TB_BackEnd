package br.com.nonetpsp.backend.repository;

import br.com.nonetpsp.backend.entity.Setor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SetorRepository
        extends JpaRepository<Setor, Long> {
}
