package com.GovTrack.app.service;

import com.GovTrack.app.dto.CatalogosRespuestaDTO;
import com.GovTrack.app.dto.OpcionDTO;
import com.GovTrack.app.repository.EstadoRequerimientoRepository;
import com.GovTrack.app.repository.PrioridadRepository;
import com.GovTrack.app.repository.TipoRequerimientoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CatalogoService {

    private final TipoRequerimientoRepository tipoRepository;
    private final PrioridadRepository prioridadRepository;
    private final EstadoRequerimientoRepository estadoRepository;

    public CatalogoService(
            TipoRequerimientoRepository tipoRepository,
            PrioridadRepository prioridadRepository,
            EstadoRequerimientoRepository estadoRepository) {

        this.tipoRepository = tipoRepository;
        this.prioridadRepository = prioridadRepository;
        this.estadoRepository = estadoRepository;
    }

    @Transactional(readOnly = true)
    public CatalogosRespuestaDTO obtener() {
        List<OpcionDTO> tipos = tipoRepository
                .findByActivoTrueOrderByNombreAsc()
                .stream()
                .map(item -> new OpcionDTO(item.getId(), item.getNombre()))
                .toList();

        List<OpcionDTO> prioridades = prioridadRepository
                .findByActivoTrueOrderByNivelAsc()
                .stream()
                .map(item -> new OpcionDTO(item.getId(), item.getNombre()))
                .toList();

        List<OpcionDTO> estados = estadoRepository
                .findByActivoTrueOrderByOrdenAsc()
                .stream()
                .map(item -> new OpcionDTO(item.getId(), item.getNombre()))
                .toList();

        return new CatalogosRespuestaDTO(tipos, prioridades, estados);
    }
}