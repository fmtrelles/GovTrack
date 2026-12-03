package com.GovTrack.app.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class AuthRespuestaDTO {

    private String token;
    private String tipo;
    private String correo;
    private Long usuarioId;
    private String nombre;
    private String area;
    private List<String> roles;
}