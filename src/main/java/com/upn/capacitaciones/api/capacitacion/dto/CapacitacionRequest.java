package com.upn.capacitaciones.api.capacitacion.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Datos de entrada para crear o actualizar una capacitación")
public class CapacitacionRequest {

    @Schema(description = "Código único del curso (máx. 10-20 caracteres)", example = "SH-010")
    @NotBlank(message = "El código es obligatorio")
    @Size(max = 20, message = "El código no debe superar los 20 caracteres")
    private String codigo;

    @Schema(description = "Título descriptivo de la capacitación", example = "Protocolos de Seguridad en Rampa")
    @NotBlank(message = "El título es obligatorio")
    @Size(max = 200, message = "El título no debe superar los 200 caracteres")
    private String titulo;

    @Schema(description = "Objetivo o tema principal del curso", example = "Inspección operativa y prevención de incidentes en plataforma aérea")
    private String temaPrompt;

    @Schema(description = "Nivel académico del curso", example = "INTERMEDIO")
    private String nivel;

    @Schema(description = "Resumen técnico o manual operativo del módulo", example = "Guía de verificación de equipos de protección personal y señalización.")
    private String contenidoResumen;

    @Schema(description = "Estado de publicación del curso", example = "PUBLICADO")
    private String estado;

    @Schema(description = "Nota mínima vigesimal requerida para aprobar (0 a 20)", example = "14.0")
    private Double notaMinima;

    @Schema(description = "Indicador de vigencia del registro", example = "true")
    private Boolean activo;

    @Schema(description = "Lista opcional de IDs de grupos reutilizables asignados a esta capacitación")
    private List<Long> grupoIds;
}
