package com.upn.capacitaciones.api.evaluacion.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReporteCapacitacionResponse {

    private Long capacitacionId;
    private String codigo;
    private String titulo;
    private String nivel;
    private Double notaMinima;
    private Long creadorId;
    private String nombreCreador;
    private String destinatarioResumen;

    private int totalAsignados;
    private int totalEvaluados;
    private int totalPendientes;
    private int totalAprobados;
    private int totalDesaprobados;
    private double promedioNotas;
    private Double notaMaxima;
    private Double notaMinimaObtenida;
    private double tasaAprobacion;

    private List<DetalleAlumnoReporteDto> alumnos;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DetalleAlumnoReporteDto {
        private Long alumnoId;
        private String nombreAlumno;
        private String emailAlumno;
        /** APROBADO | DESAPROBADO | PENDIENTE */
        private String estado;
        private Double puntaje;
        private LocalDateTime fechaEvaluacion;
        private int intentosRegistrados;
    }
}
