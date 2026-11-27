package com.udea.clima.repository;

import com.udea.clima.model.Ciudad;
import com.udea.clima.model.Clima;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface ClimaRepository extends JpaRepository<Clima, Long> {

    @EntityGraph(attributePaths = "ciudad")
    Page<Clima> findByCiudad(Ciudad ciudad, Pageable pageable);

    @EntityGraph(attributePaths = "ciudad")
    Optional<Clima> findWithCiudadById(Long id);

    boolean existsByCiudadAndFechaMedicion(Ciudad ciudad, LocalDateTime fechaMedicion);
}
