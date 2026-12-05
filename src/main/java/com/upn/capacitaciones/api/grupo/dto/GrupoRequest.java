package com.upn.capacitaciones.api.grupo.dto;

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
@Schema(description = "Datos para crear o actualizar un grupo reutilizable de alumnos")
public class GrupoRequest {

    @Schema(description = "Nombre identificativo del grupo", example = "Grupo A - Operaciones Rampa")
    @NotBlank(message = "El nombre del grupo es obligatorio")
    @Size(max = 120, message = "El nombre del grupo no debe superar 120 caracteres")
    private String nombre;

    @Schema(description = "Descripción opcional del grupo", example = "Personal operativo del turno mañana")
    @Size(max = 255, message = "La descripción no debe superar 255 caracteres")
    private String descripcion;

    @Schema(description = "Lista de IDs de los alumnos que conforman el grupo")
    private List<Long> alumnoIds;
}
