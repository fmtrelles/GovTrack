package com.GovTrack.app.repository;

import com.GovTrack.app.model.Area;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AreaRepository extends JpaRepository<Area, Long> {

    Optional<Area> findByNombreIgnoreCase(String nombre);

    Optional<Area> findBySiglasIgnoreCase(String siglas);

    boolean existsBySiglasIgnoreCase(String siglas);

    List<Area> findAllByOrderByNombreAsc();

    List<Area> findByActivoTrueOrderByNombreAsc();
}