package com.upn.capacitaciones.api.grupo.controller;

import com.upn.capacitaciones.api.grupo.dto.GrupoRequest;
import com.upn.capacitaciones.api.grupo.dto.GrupoResponse;
import com.upn.capacitaciones.api.grupo.service.GrupoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(
        name = "6. Grupos Reutilizables de Alumnos",
        description = "Creación de grupos con nombre propio reutilizables en múltiples capacitaciones, con supervisión completa para el ADMIN"
)
@RestController
@RequestMapping("/api/v1/grupos")
@RequiredArgsConstructor
public class GrupoController {

    private final GrupoService grupoService;

    @Operation(
            summary = "Listar grupos activos",
            description = "ADMIN visualiza todos los grupos indicando qué CREADOR los registró y en qué capacitaciones se usan; CREADOR visualiza sus propios grupos reutilizables."
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @GetMapping
    public ResponseEntity<List<GrupoResponse>> listar() {
        return ResponseEntity.ok(grupoService.listar());
    }

    @Operation(summary = "Obtener detalle de un grupo por su ID")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @GetMapping("/{id}")
    public ResponseEntity<GrupoResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(grupoService.obtenerPorId(id));
    }

    @Operation(summary = "Crear un nuevo grupo reutilizable de alumnos")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @PostMapping
    public ResponseEntity<GrupoResponse> crear(@Valid @RequestBody GrupoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(grupoService.crear(request));
    }

    @Operation(summary = "Actualizar nombre, descripción o alumnos integrantes de un grupo")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @PutMapping("/{id}")
    public ResponseEntity<GrupoResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody GrupoRequest request) {
        return ResponseEntity.ok(grupoService.actualizar(id, request));
    }

    @Operation(summary = "Dar de baja lógica a un grupo")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        grupoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
