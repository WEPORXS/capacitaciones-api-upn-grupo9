package com.upn.capacitaciones.api.perfil.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Solicitud para cambiar o restablecer contraseña con validación BCrypt")
public class CambioPasswordRequest {

    @Schema(description = "Contraseña actual (solo obligatoria cuando el usuario cambia su propia clave)", example = "Upn2026*")
    private String passwordActual;

    @Schema(description = "Nueva contraseña segura (mínimo 8 caracteres, mayúscula, minúscula, número y símbolo)", example = "NuevaClave2026*")
    @NotBlank(message = "La nueva contraseña es obligatoria")
    @Size(min = 8, max = 100, message = "La nueva contraseña debe tener entre 8 y 100 caracteres")
    private String nuevaPassword;
}
