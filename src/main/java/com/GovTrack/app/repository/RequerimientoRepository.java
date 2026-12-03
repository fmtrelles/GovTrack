package com.GovTrack.app.repository;

import com.GovTrack.app.model.Requerimiento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RequerimientoRepository
        extends JpaRepository<Requerimiento, Long> {

    boolean existsByTipo_Id(Long tipoId);

    boolean existsByPrioridad_Id(Long prioridadId);

    boolean existsByAreaSolicitante_IdOrAreaResponsable_Id(
            Long areaSolicitanteId,
            Long areaResponsableId
    );

    boolean existsBySolicitante_IdOrResponsable_Id(
            Long solicitanteId,
            Long responsableId
    );

    @EntityGraph(attributePaths = {
            "tipo", "prioridad", "estado", "areaSolicitante",
            "areaResponsable", "solicitante", "responsable"
    })
    @Query("""
            SELECT r
            FROM Requerimiento r
            LEFT JOIN r.responsable responsable
            WHERE (
                :verTodos = true
                OR (:verPropios = true AND r.solicitante.id = :usuarioId)
                OR (:verAsignados = true AND responsable.id = :usuarioId)
            )
            AND (:estadoId IS NULL OR r.estado.id = :estadoId)
            ORDER BY r.fechaRegistro DESC, r.id DESC
            """)
    List<Requerimiento> buscarVisibles(
            @Param("usuarioId") Long usuarioId,
            @Param("verTodos") boolean verTodos,
            @Param("verPropios") boolean verPropios,
            @Param("verAsignados") boolean verAsignados,
            @Param("estadoId") Long estadoId
    );
}