package br.com.nonetpsp.backend.repository;

import br.com.nonetpsp.backend.entity.Cargo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CargoRepository
        extends JpaRepository<Cargo, Long> {
}
