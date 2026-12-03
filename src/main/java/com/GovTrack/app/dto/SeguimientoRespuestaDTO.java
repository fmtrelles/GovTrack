package com.GovTrack.app.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeguimientoRespuestaDTO {

    private Long id;
    private String estadoAnterior;
    private String estadoNuevo;
    private String usuario;
    private String observacion;
    private LocalDateTime fecha;
}