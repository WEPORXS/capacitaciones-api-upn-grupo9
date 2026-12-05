package com.upn.capacitaciones.api.modulo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Datos para crear o editar un módulo dentro de una capacitación")
public class ModuloRequest {

    @Schema(description = "ID de la capacitación a la que pertenece el módulo", example = "1")
    @NotNull(message = "El ID de la capacitación es obligatorio")
    private Long capacitacionId;

    @Schema(description = "Número de orden secuencial del módulo", example = "1")
    private Integer orden;

    @Schema(description = "Título del módulo", example = "Módulo 1: Introducción y Normativa")
    @NotBlank(message = "El título del módulo es obligatorio")
    private String titulo;

    @Schema(description = "Descripción breve opcional del módulo", example = "Conceptos base y protocolos iniciales")
    private String descripcion;

    @Schema(description = "Indica si al finalizar este módulo se habilita una práctica/autoevaluación", example = "true")
    private Boolean tienePractica;
}
