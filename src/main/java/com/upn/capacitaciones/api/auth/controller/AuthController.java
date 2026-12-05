package com.upn.capacitaciones.api.auth.controller;

import com.upn.capacitaciones.api.auth.dto.LoginRequest;
import com.upn.capacitaciones.api.auth.dto.LoginResponse;
import com.upn.capacitaciones.api.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(
        name = "1. Autenticación (JWT)",
        description = "Validación de credenciales corporativas con BCrypt y emisión de tokens JWT firmados con HMAC-SHA256"
)
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @SecurityRequirements
    @Operation(
            summary = "Iniciar sesión y obtener token JWT",
            description = "Endpoint público (no requiere Bearer token). Valida correo y contraseña, y devuelve el token JWT junto con el rol activo (ADMIN, CREADOR o ALUMNO)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Autenticación exitosa; devuelve accessToken JWT y datos del perfil"),
            @ApiResponse(responseCode = "400", description = "Formato de correo o contraseña inválido (@Valid)"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas o cuenta inactiva")
    })
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
