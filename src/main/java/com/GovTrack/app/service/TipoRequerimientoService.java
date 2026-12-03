package com.GovTrack.app.service;

import com.GovTrack.app.dto.TipoRequerimientoRegistroDTO;
import com.GovTrack.app.dto.TipoRequerimientoRespuestaDTO;
import com.GovTrack.app.exception.RecursoNoEncontradoException;
import com.GovTrack.app.model.TipoRequerimiento;
import com.GovTrack.app.repository.RequerimientoRepository;
import com.GovTrack.app.repository.TipoRequerimientoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class TipoRequerimientoService {

    private final TipoRequerimientoRepository tipoRepository;
    private final RequerimientoRepository requerimientoRepository;

    public TipoRequerimientoService(
            TipoRequerimientoRepository tipoRepository,
            RequerimientoRepository requerimientoRepository) {

        this.tipoRepository = tipoRepository;
        this.requerimientoRepository = requerimientoRepository;
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional(readOnly = true)
    public List<TipoRequerimientoRespuestaDTO> listar() {
        return tipoRepository.findAllByOrderByNombreAsc()
                .stream()
                .map(this::convertirARespuesta)
                .toList();
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional(readOnly = true)
    public TipoRequerimientoRespuestaDTO buscarPorId(Long id) {
        return convertirARespuesta(obtenerTipo(id));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public TipoRequerimientoRespuestaDTO registrar(
            TipoRequerimientoRegistroDTO dto) {

        TipoRequerimiento tipo = new TipoRequerimiento();

        aplicarDatos(tipo, dto);

        return convertirARespuesta(tipoRepository.saveAndFlush(tipo));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public TipoRequerimientoRespuestaDTO actualizar(
            Long id,
            TipoRequerimientoRegistroDTO dto) {

        TipoRequerimiento tipo = obtenerTipo(id);

        aplicarDatos(tipo, dto);

        return convertirARespuesta(tipoRepository.saveAndFlush(tipo));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public void eliminar(Long id) {
        TipoRequerimiento tipo = obtenerTipo(id);

        if (requerimientoRepository.existsByTipo_Id(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El tipo tiene requerimientos asociados. Desactívalo en lugar de eliminarlo"
            );
        }

        tipoRepository.delete(tipo);
        tipoRepository.flush();
    }

    private void aplicarDatos(
            TipoRequerimiento tipo,
            TipoRequerimientoRegistroDTO dto) {

        String nombre = dto.getNombre().trim().toUpperCase(Locale.ROOT);

        boolean duplicado = tipoRepository.findByNombreIgnoreCase(nombre)
                .filter(item -> !item.getId().equals(tipo.getId()))
                .isPresent();

        if (duplicado) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un tipo de requerimiento con ese nombre"
            );
        }

        tipo.setNombre(nombre);
        tipo.setDescripcion(textoOpcional(dto.getDescripcion()));
        tipo.setActivo(dto.getActivo());
    }

    private String textoOpcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private TipoRequerimiento obtenerTipo(Long id) {
        return tipoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un tipo de requerimiento con ID " + id
                ));
    }

    private TipoRequerimientoRespuestaDTO convertirARespuesta(
            TipoRequerimiento tipo) {

        return TipoRequerimientoRespuestaDTO.builder()
                .id(tipo.getId())
                .nombre(tipo.getNombre())
                .descripcion(tipo.getDescripcion())
                .activo(tipo.getActivo())
                .build();
    }
}