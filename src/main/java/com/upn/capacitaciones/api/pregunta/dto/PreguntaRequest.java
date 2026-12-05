package com.upn.capacitaciones.api.pregunta.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Datos de entrada para crear o actualizar una pregunta (de práctica de módulo o de Examen Final)")
public class PreguntaRequest {

    @Schema(description = "ID de la capacitación a la que pertenece la pregunta", example = "1")
    @NotNull(message = "El ID de la capacitación es obligatorio")
    private Long capacitacionId;

    @Schema(description = "ID opcional del módulo (NULL = Examen Final del curso; con ID = Práctica del Módulo)", example = "1")
    private Long moduloId;

    @Schema(description = "Texto del enunciado de la pregunta", example = "¿Cuál es la distancia mínima de seguridad alrededor de una aeronave con motores encendidos?")
    @NotBlank(message = "El enunciado de la pregunta es obligatorio")
    private String enunciado;

    @Schema(description = "Alternativa A", example = "7.5 metros en zona delantera de admisión")
    @NotBlank(message = "La opción A es obligatoria")
    private String opcionA;

    @Schema(description = "Alternativa B", example = "1 metro sin señalización")
    @NotBlank(message = "La opción B es obligatoria")
    private String opcionB;

    @Schema(description = "Alternativa C", example = "No existe distancia mínima")
    @NotBlank(message = "La opción C es obligatoria")
    private String opcionC;

    @Schema(description = "Alternativa D", example = "Solo aplica de noche")
    @NotBlank(message = "La opción D es obligatoria")
    private String opcionD;

    @Schema(description = "Letra de la alternativa correcta (A, B, C o D)", example = "A")
    @NotBlank(message = "La respuesta correcta es obligatoria (A, B, C o D)")
    @Pattern(regexp = "^[ABCDabcd]$", message = "La respuesta correcta debe ser A, B, C o D")
    private String respuestaCorrecta;

    @Schema(description = "Sustento técnico de la respuesta correcta", example = "Según manual IATA IGOM de seguridad en plataforma.")
    private String justificacion;
}
