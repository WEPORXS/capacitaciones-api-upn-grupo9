package com.upn.capacitaciones.api.quiz.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizPreguntaRequest {

    @NotNull(message = "La capacitación es obligatoria")
    private Long capacitacionId;

    @NotBlank(message = "El enunciado de la pregunta es obligatorio")
    @Size(max = 1000, message = "El enunciado no debe superar los 1000 caracteres")
    private String enunciado;

    @Size(max = 500, message = "La URL de la imagen es demasiado larga")
    private String imagenUrl;

    @NotNull(message = "Indique si la pregunta tiene 2 o 4 opciones")
    @Min(value = 2, message = "Solo se permiten 2 o 4 opciones")
    @Max(value = 4, message = "Solo se permiten 2 o 4 opciones")
    private Integer cantidadOpciones;

    @NotBlank(message = "La opción A es obligatoria")
    @Size(max = 300)
    private String opcionA;

    @NotBlank(message = "La opción B es obligatoria")
    @Size(max = 300)
    private String opcionB;

    @Size(max = 300)
    private String opcionC;

    @Size(max = 300)
    private String opcionD;

    @NotBlank(message = "Debe marcar la respuesta correcta (A, B, C o D)")
    @Pattern(regexp = "^[ABCDabcd]$", message = "La respuesta correcta debe ser A, B, C o D")
    private String respuestaCorrecta;

    @Min(value = 5, message = "El tiempo mínimo es 5 segundos")
    @Max(value = 60, message = "El tiempo máximo es 60 segundos")
    private Integer tiempoSegundos;

    private Integer orden;
}
