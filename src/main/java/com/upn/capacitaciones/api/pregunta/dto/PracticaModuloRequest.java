package com.upn.capacitaciones.api.pregunta.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
public class PracticaModuloRequest {

    @NotNull(message = "El ID del módulo es obligatorio")
    private Long moduloId;

    @NotEmpty(message = "Debe marcar sus respuestas para revisar la práctica")
    private Map<Long, String> respuestas;
}
