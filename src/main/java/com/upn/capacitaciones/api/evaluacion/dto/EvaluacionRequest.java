package com.upn.capacitaciones.api.evaluacion.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
@Schema(description = "Envío de respuestas del alumno para calificar una capacitación (intento único)")
public class EvaluacionRequest {

    @Schema(description = "ID de la capacitación evaluada", example = "1")
    @NotNull(message = "El ID de la capacitación es obligatorio")
    private Long capacitacionId;

    @Schema(
            description = "Mapa de respuestas marcadas donde la clave es el ID de la pregunta y el valor la letra elegida (A, B, C o D)",
            example = "{\"1\": \"A\", \"2\": \"C\"}"
    )
    @NotEmpty(message = "Debe enviar las respuestas del examen")
    private Map<Long, String> respuestas;
}
