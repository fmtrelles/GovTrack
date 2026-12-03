package com.GovTrack.app.service;

import com.GovTrack.app.dto.PrioridadRegistroDTO;
import com.GovTrack.app.dto.PrioridadRespuestaDTO;
import com.GovTrack.app.exception.RecursoNoEncontradoException;
import com.GovTrack.app.model.Prioridad;
import com.GovTrack.app.repository.PrioridadRepository;
import com.GovTrack.app.repository.RequerimientoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class PrioridadService {

    private final PrioridadRepository prioridadRepository;
    private final RequerimientoRepository requerimientoRepository;

    public PrioridadService(
            PrioridadRepository prioridadRepository,
            RequerimientoRepository requerimientoRepository) {

        this.prioridadRepository = prioridadRepository;
        this.requerimientoRepository = requerimientoRepository;
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional(readOnly = true)
    public List<PrioridadRespuestaDTO> listar() {
        return prioridadRepository.findAllByOrderByNivelAsc()
                .stream()
                .map(this::convertirARespuesta)
                .toList();
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional(readOnly = true)
    public PrioridadRespuestaDTO buscarPorId(Long id) {
        return convertirARespuesta(obtenerPrioridad(id));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public PrioridadRespuestaDTO registrar(PrioridadRegistroDTO dto) {
        Prioridad prioridad = new Prioridad();

        aplicarDatos(prioridad, dto);

        return convertirARespuesta(prioridadRepository.saveAndFlush(prioridad));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public PrioridadRespuestaDTO actualizar(
            Long id,
            PrioridadRegistroDTO dto) {

        Prioridad prioridad = obtenerPrioridad(id);

        aplicarDatos(prioridad, dto);

        return convertirARespuesta(prioridadRepository.saveAndFlush(prioridad));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public void eliminar(Long id) {
        Prioridad prioridad = obtenerPrioridad(id);

        if (requerimientoRepository.existsByPrioridad_Id(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La prioridad tiene requerimientos asociados. Desactívala en lugar de eliminarla"
            );
        }

        prioridadRepository.delete(prioridad);
        prioridadRepository.flush();
    }

    private void aplicarDatos(
            Prioridad prioridad,
            PrioridadRegistroDTO dto) {

        String nombre = dto.getNombre().trim().toUpperCase(Locale.ROOT);

        boolean nombreDuplicado = prioridadRepository
                .findByNombreIgnoreCase(nombre)
                .filter(item -> !item.getId().equals(prioridad.getId()))
                .isPresent();

        if (nombreDuplicado) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una prioridad con ese nombre"
            );
        }

        boolean nivelDuplicado = prioridadRepository
                .findByNivel(dto.getNivel())
                .filter(item -> !item.getId().equals(prioridad.getId()))
                .isPresent();

        if (nivelDuplicado) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una prioridad con ese nivel"
            );
        }

        prioridad.setNombre(nombre);
        prioridad.setNivel(dto.getNivel());
        prioridad.setDescripcion(textoOpcional(dto.getDescripcion()));
        prioridad.setActivo(dto.getActivo());
    }

    private String textoOpcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private Prioridad obtenerPrioridad(Long id) {
        return prioridadRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una prioridad con ID " + id
                ));
    }

    private PrioridadRespuestaDTO convertirARespuesta(Prioridad prioridad) {
        return PrioridadRespuestaDTO.builder()
                .id(prioridad.getId())
                .nombre(prioridad.getNombre())
                .nivel(prioridad.getNivel())
                .descripcion(prioridad.getDescripcion())
                .activo(prioridad.getActivo())
                .build();
    }
}