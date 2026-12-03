package com.GovTrack.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AreaRegistroDTO {

    @NotBlank(message = "El nombre del área es obligatorio")
    @Size(max = 100, message = "El nombre no debe superar los 100 caracteres")
    private String nombre;

    @NotBlank(message = "Las siglas son obligatorias")
    @Size(max = 20, message = "Las siglas no deben superar los 20 caracteres")
    @Pattern(
            regexp = "^[A-Za-z0-9]+$",
            message = "Las siglas solo pueden contener letras y números"
    )
    private String siglas;

    @NotNull(message = "Indica si el área está activa")
    private Boolean activo;
}