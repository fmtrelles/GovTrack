package com.GovTrack.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TipoRequerimientoRegistroDTO {

    @NotBlank(message = "El nombre del tipo es obligatorio")
    @Size(max = 80, message = "El nombre no debe superar los 80 caracteres")
    private String nombre;

    @Size(max = 250, message = "La descripción no debe superar los 250 caracteres")
    private String descripcion;

    @NotNull(message = "Indica si el tipo está activo")
    private Boolean activo;
}