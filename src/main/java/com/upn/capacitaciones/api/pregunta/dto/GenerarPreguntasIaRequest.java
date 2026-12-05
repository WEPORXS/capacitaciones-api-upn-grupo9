package com.upn.capacitaciones.api.pregunta.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Parámetros para generar preguntas con Google Gemini IA para un módulo o para el Examen Final")
public class GenerarPreguntasIaRequest {

    @Schema(description = "ID de la capacitación", example = "1")
    @NotNull(message = "El ID de la capacitación es obligatorio")
    private Long capacitacionId;

    @Schema(description = "ID del módulo (NULL = generar para el Examen Final del curso; con ID = generar para ese módulo)", example = "1")
    private Long moduloId;

    @Schema(description = "Cantidad de preguntas a generar (1 a 30, ej. 5 o 25)", example = "5")
    @Min(value = 1, message = "Debe generar al menos 1 pregunta")
    @Max(value = 30, message = "El máximo por lote es 30 preguntas")
    private int cantidad;

    @Schema(description = "Texto o resumen opcional escrito por el instructor; si se omite, se lee el contenido de los módulos del curso")
    private String textoResumen;
}
