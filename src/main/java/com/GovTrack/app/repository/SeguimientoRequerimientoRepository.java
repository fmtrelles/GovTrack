package com.GovTrack.app.repository;

import com.GovTrack.app.model.SeguimientoRequerimiento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SeguimientoRequerimientoRepository
        extends JpaRepository<SeguimientoRequerimiento, Long> {

    @EntityGraph(attributePaths = {"estadoAnterior", "estadoNuevo", "usuario"})
    List<SeguimientoRequerimiento> findByRequerimiento_IdOrderByFechaAscIdAsc(
            Long requerimientoId
    );

    boolean existsByUsuario_Id(Long usuarioId);

    @Modifying
    @Query("""
            DELETE FROM SeguimientoRequerimiento s
            WHERE s.requerimiento.id = :requerimientoId
            """)
    void eliminarPorRequerimiento(
            @Param("requerimientoId") Long requerimientoId
    );
}