package com.GovTrack.app.repository;

import com.GovTrack.app.model.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @EntityGraph(attributePaths = {"area"})
    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByArea_Id(Long areaId);

    boolean existsByActivoTrueAndRoles_NombreIgnoreCase(String rol);

    @EntityGraph(attributePaths = {"area", "roles"})
    List<Usuario> findAllByOrderByApellidosAscNombresAsc();

    @Query("""
            SELECT DISTINCT u
            FROM Usuario u
            JOIN FETCH u.area
            JOIN u.roles r
            WHERE u.activo = true
            AND r.activo = true
            AND UPPER(r.nombre) = 'RESPONSABLE'
            ORDER BY u.apellidos, u.nombres
            """)
    List<Usuario> buscarResponsablesActivos();
}