package com.upn.capacitaciones.api.quiz.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizPreguntaResponse {

    private Long quizPreguntaId;
    private Long capacitacionId;
    private String enunciado;
    private String imagenUrl;
    private Integer cantidadOpciones;
    private String opcionA;
    private String opcionB;
    private String opcionC;
    private String opcionD;
    private String respuestaCorrecta;
    private Integer tiempoSegundos;
    private Integer orden;
    private Boolean activo;
}
