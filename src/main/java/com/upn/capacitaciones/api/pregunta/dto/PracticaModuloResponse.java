package com.upn.capacitaciones.api.pregunta.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.Map;

@Getter
@Builder
public class PracticaModuloResponse {
    private Long moduloId;
    private int totalPreguntas;
    private int aciertos;
    private double porcentaje;
    private Map<Long, DetallePracticaPregunta> detallePorPregunta;

    @Getter
    @Builder
    public static class DetallePracticaPregunta {
        private boolean acertada;
        private String respuestaMarcada;
        private String respuestaCorrecta;
        private String justificacion;
    }
}
