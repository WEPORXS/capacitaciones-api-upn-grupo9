package com.upn.capacitaciones.api.quiz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizResponderRequest {

    @NotBlank(message = "Token de jugador requerido")
    private String tokenJugador;

    @NotNull(message = "ID de pregunta requerido")
    private Long quizPreguntaId;

    @NotBlank(message = "Seleccione una alternativa")
    @Pattern(regexp = "^[ABCDabcd]$", message = "La opción debe ser A, B, C o D")
    private String opcionMarcada;
}
