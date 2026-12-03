package com.GovTrack.app.service;

import com.GovTrack.app.dto.AreaRegistroDTO;
import com.GovTrack.app.dto.AreaRespuestaDTO;
import com.GovTrack.app.exception.RecursoNoEncontradoException;
import com.GovTrack.app.model.Area;
import com.GovTrack.app.repository.AreaRepository;
import com.GovTrack.app.repository.RequerimientoRepository;
import com.GovTrack.app.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class AreaService {

    private final AreaRepository areaRepository;
    private final UsuarioRepository usuarioRepository;
    private final RequerimientoRepository requerimientoRepository;

    public AreaService(
            AreaRepository areaRepository,
            UsuarioRepository usuarioRepository,
            RequerimientoRepository requerimientoRepository) {

        this.areaRepository = areaRepository;
        this.usuarioRepository = usuarioRepository;
        this.requerimientoRepository = requerimientoRepository;
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional(readOnly = true)
    public List<AreaRespuestaDTO> listar() {
        return areaRepository.findAllByOrderByNombreAsc()
                .stream()
                .map(this::convertirARespuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AreaRespuestaDTO> listarActivas() {
        return areaRepository.findByActivoTrueOrderByNombreAsc()
                .stream()
                .map(this::convertirARespuesta)
                .toList();
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional(readOnly = true)
    public AreaRespuestaDTO buscarPorId(Long id) {
        return convertirARespuesta(obtenerArea(id));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public AreaRespuestaDTO registrar(AreaRegistroDTO dto) {
        Area area = new Area();

        aplicarDatos(area, dto);

        return convertirARespuesta(areaRepository.saveAndFlush(area));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public AreaRespuestaDTO actualizar(Long id, AreaRegistroDTO dto) {
        Area area = obtenerArea(id);

        aplicarDatos(area, dto);

        return convertirARespuesta(areaRepository.saveAndFlush(area));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public void eliminar(Long id) {
        Area area = obtenerArea(id);

        if (usuarioRepository.existsByArea_Id(id)
                || requerimientoRepository
                .existsByAreaSolicitante_IdOrAreaResponsable_Id(id, id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El área tiene usuarios o requerimientos asociados. Desactívala en lugar de eliminarla"
            );
        }

        areaRepository.delete(area);
        areaRepository.flush();
    }

    private void aplicarDatos(Area area, AreaRegistroDTO dto) {
        String nombre = dto.getNombre().trim();
        String siglas = dto.getSiglas().trim().toUpperCase(Locale.ROOT);

        boolean nombreDuplicado = areaRepository.findByNombreIgnoreCase(nombre)
                .filter(item -> !item.getId().equals(area.getId()))
                .isPresent();

        if (nombreDuplicado) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un área con ese nombre"
            );
        }

        boolean siglasDuplicadas = areaRepository.findBySiglasIgnoreCase(siglas)
                .filter(item -> !item.getId().equals(area.getId()))
                .isPresent();

        if (siglasDuplicadas) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un área con esas siglas"
            );
        }

        area.setNombre(nombre);
        area.setSiglas(siglas);
        area.setActivo(dto.getActivo());
    }

    private Area obtenerArea(Long id) {
        return areaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un área con ID " + id
                ));
    }

    private AreaRespuestaDTO convertirARespuesta(Area area) {
        return AreaRespuestaDTO.builder()
                .id(area.getId())
                .nombre(area.getNombre())
                .siglas(area.getSiglas())
                .activo(area.getActivo())
                .build();
    }
}