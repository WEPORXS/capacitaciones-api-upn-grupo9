package com.upn.capacitaciones.api.quiz.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizResponderResponse {

    private Boolean registrada;
    private Boolean esCorrecta;
    private Integer puntosObtenidos;
    private Integer puntajeTotal;
    private Long tiempoMs;
    private String mensaje;
}
