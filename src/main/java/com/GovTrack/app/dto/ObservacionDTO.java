package com.GovTrack.app.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ObservacionDTO {

    @Size(max = 800, message = "La observación no debe superar los 800 caracteres")
    private String observacion;
}