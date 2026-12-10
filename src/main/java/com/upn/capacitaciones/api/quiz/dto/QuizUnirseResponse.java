package com.upn.capacitaciones.api.quiz.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizUnirseResponse {

    private Long sesionId;
    private String pin;
    private Long participanteId;
    private String nombreCompleto;
    private String avatarId;
    private String tokenJugador;
    private QuizEstadoVivoDto estadoActual;
}
