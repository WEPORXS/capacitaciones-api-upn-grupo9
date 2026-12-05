package com.upn.capacitaciones.api.modulo.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class ModuloResponse {
    private Long moduloId;
    private Long capacitacionId;
    private Integer orden;
    private String titulo;
    private String descripcion;
    private Boolean tienePractica;
    private Boolean activo;
    private List<SubmoduloResponse> submodulos;
}
