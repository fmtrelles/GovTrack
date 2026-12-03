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
public class PrioridadRespuestaDTO {

    private Long id;
    private String nombre;
    private Integer nivel;
    private String descripcion;
    private Boolean activo;
}