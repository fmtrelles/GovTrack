package com.GovTrack.app.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PrioridadRegistroDTO {

    @NotBlank(message = "El nombre de la prioridad es obligatorio")
    @Size(max = 50, message = "El nombre no debe superar los 50 caracteres")
    private String nombre;

    @NotNull(message = "El nivel es obligatorio")
    @Positive(message = "El nivel debe ser mayor que cero")
    @Max(value = 99, message = "El nivel no debe ser mayor que 99")
    private Integer nivel;

    @Size(max = 250, message = "La descripción no debe superar los 250 caracteres")
    private String descripcion;

    @NotNull(message = "Indica si la prioridad está activa")
    private Boolean activo;
}