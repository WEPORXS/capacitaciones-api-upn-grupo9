package com.upn.capacitaciones.api.modulo.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class SubmoduloResponse {
    private Long submoduloId;
    private Long moduloId;
    private Long submoduloPadreId;
    private Integer orden;
    private String titulo;
    private String contenido;
    private String imagenUrl;
    private String videoUrl;
    private Boolean activo;
    private List<ArchivoAdjuntoDto> archivosAdjuntos;
    private List<SubmoduloResponse> submodulosHijos;
}
