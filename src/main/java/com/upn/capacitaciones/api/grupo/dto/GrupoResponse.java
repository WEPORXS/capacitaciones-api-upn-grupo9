package com.upn.capacitaciones.api.grupo.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GrupoResponse {

    private Long grupoId;
    private String nombre;
    private String descripcion;
    private Boolean activo;
    private LocalDateTime fechaCreacion;
    private Long creadorId;
    private String nombreCreador;
    private String emailCreador;
    private int totalAlumnos;
    private List<AlumnoGrupoDto> alumnos;
    private List<CapacitacionGrupoDto> capacitacionesAsignadas;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AlumnoGrupoDto {
        private Long perfilId;
        private String nombreCompleto;
        private String email;
        private Boolean activo;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CapacitacionGrupoDto {
        private Long capacitacionId;
        private String codigo;
        private String titulo;
    }
}
