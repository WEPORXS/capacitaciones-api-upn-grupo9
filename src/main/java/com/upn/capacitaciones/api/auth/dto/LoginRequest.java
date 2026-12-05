package com.upn.capacitaciones.api.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Credenciales de acceso corporativo para obtener un token JWT")
public class LoginRequest {

    @Schema(description = "Correo electrónico institucional del usuario", example = "admin@upn.edu.pe")
    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Formato de correo inválido")
    private String email;

    @Schema(description = "Contraseña del usuario", example = "Upn2026*")
    @NotBlank(message = "La contraseña es obligatoria")
    private String password;
}
