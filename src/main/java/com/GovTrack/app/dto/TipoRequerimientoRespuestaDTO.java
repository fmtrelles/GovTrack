package com.GovTrack.app.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TipoRequerimientoRespuestaDTO {

    private Long id;
    private String nombre;
    private String descripcion;
    private Boolean activo;
}