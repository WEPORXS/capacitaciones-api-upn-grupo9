package com.upn.capacitaciones.api.capacitacion.dto;

import lombok.*;

import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CapacitacionResponse {
    private Long capacitacionId;
    private String codigo;
    private String titulo;
    private String temaPrompt;
    private String nivel;
    private String contenidoResumen;
    private String estado;
    private Double notaMinima;
    private Boolean activo;
    private Long creadorId;
    private String nombreCreador;
    private List<Long> grupoIds;
    private List<String> nombresGrupos;
}
