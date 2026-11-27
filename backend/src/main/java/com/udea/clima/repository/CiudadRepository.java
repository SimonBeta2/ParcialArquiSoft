package com.udea.clima.repository;

import com.udea.clima.model.Ciudad;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CiudadRepository extends JpaRepository<Ciudad, Long> {

    Optional<Ciudad> findByNombreNormalizadoAndPaisNormalizado(String nombreNormalizado, String paisNormalizado);

    Page<Ciudad> findByPaisNormalizado(String paisNormalizado, Pageable pageable);
}
