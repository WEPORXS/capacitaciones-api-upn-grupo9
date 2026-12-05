package com.upn.capacitaciones.api.modulo.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArchivoAdjuntoDto {
    private String nombre;
    private String url;
    private String tipo;
    private Long tamanoKb;
}
