package com.upn.capacitaciones.api.modulo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Datos para crear o editar un submódulo (1.1) o sub-submódulo (1.1.1)")
public class SubmoduloRequest {

    @Schema(description = "ID opcional del submódulo padre (para crear un 1.1.1 dentro de 1.1)")
    private Long submoduloPadreId;

    @Schema(description = "Orden secuencial", example = "1")
    private Integer orden;

    @Schema(description = "Título del submódulo", example = "Equipos de protección personal en rampa")
    @NotBlank(message = "El título del submódulo es obligatorio")
    private String titulo;

    @Schema(description = "Contenido enriquecido HTML (negrita, cursiva, tachado, listas e imágenes)")
    private String contenido;

    @Schema(description = "URL opcional de imagen destacada")
    private String imagenUrl;

    @Schema(description = "URL opcional de video adjunto (YouTube / embed)")
    private String videoUrl;

    @Schema(description = "Lista de documentos adjuntos (PDF, Word, PPT)")
    private List<ArchivoAdjuntoDto> archivosAdjuntos;
}
