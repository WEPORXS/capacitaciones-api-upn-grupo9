package com.upn.capacitaciones.api.quiz.dto;

import com.upn.capacitaciones.api.quiz.entity.EstadoQuizSesion;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizReporteSesionDto {

    private Long sesionId;
    private String pin;
    private Long capacitacionId;
    private String capacitacionCodigo;
    private String capacitacionTitulo;
    private EstadoQuizSesion estado;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaFin;
    private Integer totalParticipantes;
    private Integer totalPreguntas;
    private Double porcentajeAciertoGlobal;

    private List<RankingParticipanteDetalle> ranking;
    private List<EstadisticaPreguntaDetalle> estadisticasPorPregunta;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RankingParticipanteDetalle {
        private Integer posicion;
        private Long participanteId;
        private String nombreCompleto;
        private String avatarId;
        private Integer puntajeTotal;
        private Integer aciertos;
        private Integer totalRespondidas;
        private Long tiempoPromedioMs;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EstadisticaPreguntaDetalle {
        private Integer numero;
        private Long quizPreguntaId;
        private String enunciado;
        private String respuestaCorrecta;
        private Integer totalRespuestas;
        private Integer totalAciertos;
        private Double porcentajeAcierto;
        private Map<String, Long> distribucion;
    }
}
