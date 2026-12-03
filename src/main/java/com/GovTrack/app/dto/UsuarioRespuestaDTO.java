package com.GovTrack.app.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioRespuestaDTO {

    private Long id;
    private String nombres;
    private String apellidos;
    private String correo;
    private Boolean activo;

    private Long areaId;
    private String area;

    private List<Long> rolIds;
    private List<String> roles;
}