package com.upn.capacitaciones.api.pregunta.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GenerarPreguntasIaResponse {
    private Long capacitacionId;
    private Long moduloId;
    private String destinoDescripcion;
    private List<PreguntaBorradorIaDto> preguntas;
}
