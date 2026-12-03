package com.GovTrack.app.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class AprobacionDTO {

    @NotNull(message = "El responsable es obligatorio")
    @Positive(message = "El identificador del responsable debe ser positivo")
    private Long responsableId;

    @NotNull(message = "La fecha límite de atención es obligatoria")
    @FutureOrPresent(message = "La fecha límite no puede ser anterior a hoy")
    private LocalDate fechaLimiteAtencion;

    @Size(max = 800, message = "La observación no debe superar los 800 caracteres")
    private String observacion;
}