package com.GovTrack.app.dto;

import java.util.List;

public record CatalogosRespuestaDTO(
        List<OpcionDTO> tipos,
        List<OpcionDTO> prioridades,
        List<OpcionDTO> estados) {
}