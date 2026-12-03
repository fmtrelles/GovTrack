package com.GovTrack.app.repository;

import com.GovTrack.app.model.Prioridad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PrioridadRepository extends JpaRepository<Prioridad, Long> {

    Optional<Prioridad> findByNombreIgnoreCase(String nombre);

    Optional<Prioridad> findByNivel(Integer nivel);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNivel(Integer nivel);

    Optional<Prioridad> findTopByOrderByNivelDesc();

    List<Prioridad> findAllByOrderByNivelAsc();

    List<Prioridad> findByActivoTrueOrderByNivelAsc();
}