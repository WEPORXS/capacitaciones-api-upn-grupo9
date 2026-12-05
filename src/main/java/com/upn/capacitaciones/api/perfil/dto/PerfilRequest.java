package com.upn.capacitaciones.api.perfil.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Datos de entrada para registrar o actualizar un perfil de usuario corporativo")
public class PerfilRequest {

    @Schema(description = "Nombre completo del colaborador", example = "Carlos Mendoza Quispe")
    @NotBlank(message = "El nombre completo es obligatorio")
    private String nombreCompleto;

    @Schema(description = "Correo electrónico corporativo único", example = "cmendoza@upn.edu.pe")
    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El formato del correo es inválido")
    private String email;

    @Schema(description = "Contraseña segura (mín. 8 caracteres, mayúscula, minúscula, número y carácter especial)", example = "Upn2026*")
    @NotBlank(message = "La contraseña es obligatoria")
    private String password;

    @Schema(description = "Rol del sistema asignado al usuario", example = "ALUMNO", allowableValues = {"ADMIN", "CREADOR", "ALUMNO"})
    @NotBlank(message = "El rol es obligatorio (ADMIN, CREADOR o ALUMNO)")
    @Pattern(regexp = "^(ADMIN|CREADOR|ALUMNO)$", message = "El rol debe ser ADMIN, CREADOR o ALUMNO")
    private String rol;

    @Schema(description = "Indicador de cuenta activa", example = "true")
    private Boolean activo;
}
