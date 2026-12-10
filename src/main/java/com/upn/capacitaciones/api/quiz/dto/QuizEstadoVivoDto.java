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
public class QuizEstadoVivoDto {

    private Long sesionId;
    private String pin;
    private Long capacitacionId;
    private String capacitacionCodigo;
    private String capacitacionTitulo;
    private EstadoQuizSesion estado;
    private Integer preguntaActualIdx;
    private Integer totalPreguntas;
    private Integer duracionSegundos;
    private Integer segundosRestantes;
    private Long preguntaInicioMs;
    private Long servidorAhoraMs;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaFin;

    private PreguntaActivaDto preguntaActual;
    private Integer totalRespuestasPreguntaActual;
    private Map<String, Long> distribucionOpciones;
    private List<ParticipanteRankingDto> participantes;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PreguntaActivaDto {
        private Long quizPreguntaId;
        private Integer numero;
        private String enunciado;
        private String imagenUrl;
        private Integer cantidadOpciones;
        private String opcionA;
        private String opcionB;
        private String opcionC;
        private String opcionD;
        private Integer tiempoSegundos;
        /** Solo se envía cuando estado == RESULTADO_PREGUNTA para evitar trampas en el cliente */
        private String respuestaCorrecta;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ParticipanteRankingDto {
        private Long participanteId;
        private String nombreCompleto;
        private String avatarId;
        private Integer puntajeTotal;
        private Integer posicion;
    }
}
