package com.upn.capacitaciones.api.perfil.controller;

import com.upn.capacitaciones.api.perfil.dto.CambioPasswordRequest;
import com.upn.capacitaciones.api.perfil.dto.PerfilRequest;
import com.upn.capacitaciones.api.perfil.dto.PerfilResponse;
import com.upn.capacitaciones.api.perfil.service.PerfilService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(
        name = "5. Usuarios y Roles (RBAC)",
        description = "Administración de perfiles corporativos, gestión de alumnos propios por CREADOR, cambio de contraseña y cifrado BCrypt"
)
@RestController
@RequestMapping("/api/v1/perfiles")
@RequiredArgsConstructor
public class PerfilController {

    private final PerfilService perfilService;

    @Operation(
            summary = "Listar perfiles según el rol autenticado",
            description = "ADMIN visualiza todos los usuarios indicando qué CREADOR los registró y sus grupos; CREADOR visualiza únicamente sus alumnos."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de perfiles obtenida correctamente"),
            @ApiResponse(responseCode = "401", description = "Token JWT requerido"),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente (Solo ADMIN o CREADOR)")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @GetMapping
    public ResponseEntity<List<PerfilResponse>> listar() {
        return ResponseEntity.ok(perfilService.listar());
    }

    @Operation(
            summary = "Obtener perfil de usuario por ID",
            description = "Roles permitidos: ADMIN y CREADOR (solo sobre sus propios alumnos)."
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @GetMapping("/{id}")
    public ResponseEntity<PerfilResponse> obtenerPorId(
            @Parameter(description = "ID del perfil a consultar", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(perfilService.obtenerPorId(id));
    }

    @Operation(
            summary = "Crear nuevo perfil corporativo con contraseña cifrada BCrypt",
            description = "ADMIN puede crear cualquier rol; CREADOR únicamente puede registrar cuentas con rol ALUMNO vinculadas a su cuenta."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Perfil creado exitosamente"),
            @ApiResponse(responseCode = "400", description = "Incumplimiento de validación o política de contraseña"),
            @ApiResponse(responseCode = "401", description = "Token JWT requerido"),
            @ApiResponse(responseCode = "403", description = "Operación o rol no permitido"),
            @ApiResponse(responseCode = "409", description = "Ya existe un usuario con ese correo electrónico")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @PostMapping
    public ResponseEntity<PerfilResponse> crear(@Valid @RequestBody PerfilRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(perfilService.crear(request));
    }

    @Operation(
            summary = "Actualizar datos completos de un perfil existente",
            description = "Exclusivo para rol ADMIN."
    )
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<PerfilResponse> actualizar(
            @Parameter(description = "ID del perfil a actualizar", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody PerfilRequest request) {
        return ResponseEntity.ok(perfilService.actualizar(id, request));
    }

    @Operation(
            summary = "Activar o dar de baja lógica a un usuario",
            description = "Permite a ADMIN cambiar el estado de cualquier cuenta y a CREADOR dar de baja o reactivar a sus propios alumnos."
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @PutMapping("/{id}/estado")
    public ResponseEntity<PerfilResponse> cambiarEstado(
            @Parameter(description = "ID del perfil", example = "3")
            @PathVariable Long id,
            @Parameter(description = "true para reactivar, false para dar de baja", example = "true")
            @RequestParam boolean activo) {
        return ResponseEntity.ok(perfilService.cambiarEstado(id, activo));
    }

    @Operation(
            summary = "Restablecer o cambiar la contraseña de un usuario (ADMIN o CREADOR)",
            description = "ADMIN puede cambiar la clave de cualquier cuenta; CREADOR puede cambiar la clave de sus propios alumnos o la suya."
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @PutMapping("/{id}/password")
    public ResponseEntity<Map<String, String>> cambiarPasswordUsuario(
            @PathVariable Long id,
            @Valid @RequestBody CambioPasswordRequest request) {
        perfilService.cambiarPasswordUsuario(id, request);
        return ResponseEntity.ok(Map.of("message", "Contraseña actualizada correctamente"));
    }

    @Operation(
            summary = "Cambiar mi propia contraseña validando la clave actual",
            description = "Disponible para ADMIN, CREADOR y ALUMNO."
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR', 'ALUMNO')")
    @PutMapping("/mi-password")
    public ResponseEntity<Map<String, String>> cambiarMiPassword(
            @Valid @RequestBody CambioPasswordRequest request) {
        perfilService.cambiarMiPassword(request);
        return ResponseEntity.ok(Map.of("message", "Su contraseña se actualizó correctamente"));
    }

    @Operation(
            summary = "Dar de baja lógica a un perfil de usuario",
            description = "Marca el perfil como inactivo (activo = false). ADMIN sobre cualquier cuenta; CREADOR sobre sus propios alumnos."
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @Parameter(description = "ID del perfil a dar de baja", example = "3")
            @PathVariable Long id) {
        perfilService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
