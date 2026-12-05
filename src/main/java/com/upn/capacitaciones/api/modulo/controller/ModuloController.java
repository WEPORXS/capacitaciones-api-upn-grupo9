package com.upn.capacitaciones.api.modulo.controller;

import com.upn.capacitaciones.api.modulo.dto.ModuloRequest;
import com.upn.capacitaciones.api.modulo.dto.ModuloResponse;
import com.upn.capacitaciones.api.modulo.dto.SubmoduloRequest;
import com.upn.capacitaciones.api.modulo.dto.SubmoduloResponse;
import com.upn.capacitaciones.api.modulo.service.ModuloService;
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
        name = "2B. Módulos y Submódulos del Curso",
        description = "Estructura jerárquica estilo Cisco NetAcad: módulos, subtemas multimedia (texto, imagen y video por link) y prácticas opcionales"
)
@RestController
@RequestMapping("/api/v1/modulos")
@RequiredArgsConstructor
public class ModuloController {

    private final ModuloService moduloService;

    @Operation(summary = "Listar módulos y submódulos activos de una capacitación")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR', 'ALUMNO')")
    @GetMapping
    public ResponseEntity<List<ModuloResponse>> listarPorCapacitacion(@RequestParam Long capacitacionId) {
        return ResponseEntity.ok(moduloService.listarPorCapacitacion(capacitacionId));
    }

    @Operation(summary = "Crear un nuevo módulo dentro de una capacitación")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @PostMapping
    public ResponseEntity<ModuloResponse> crearModulo(@Valid @RequestBody ModuloRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(moduloService.crearModulo(request));
    }

    @Operation(summary = "Actualizar título, orden o interruptor de práctica de un módulo")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @PutMapping("/{moduloId}")
    public ResponseEntity<ModuloResponse> actualizarModulo(
            @PathVariable Long moduloId,
            @Valid @RequestBody ModuloRequest request) {
        return ResponseEntity.ok(moduloService.actualizarModulo(moduloId, request));
    }

    @Operation(summary = "Dar de baja lógica a un módulo")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @DeleteMapping("/{moduloId}")
    public ResponseEntity<Void> eliminarModulo(@PathVariable Long moduloId) {
        moduloService.eliminarModulo(moduloId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Agregar un submódulo (subtema con texto, link de imagen y/o link de video)")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @PostMapping("/{moduloId}/submodulos")
    public ResponseEntity<SubmoduloResponse> crearSubmodulo(
            @PathVariable Long moduloId,
            @Valid @RequestBody SubmoduloRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(moduloService.crearSubmodulo(moduloId, request));
    }

    @Operation(summary = "Actualizar un submódulo existente")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @PutMapping("/submodulos/{submoduloId}")
    public ResponseEntity<SubmoduloResponse> actualizarSubmodulo(
            @PathVariable Long submoduloId,
            @Valid @RequestBody SubmoduloRequest request) {
        return ResponseEntity.ok(moduloService.actualizarSubmodulo(submoduloId, request));
    }

    @Operation(summary = "Dar de baja lógica a un submódulo")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @DeleteMapping("/submodulos/{submoduloId}")
    public ResponseEntity<Void> eliminarSubmodulo(@PathVariable Long submoduloId) {
        moduloService.eliminarSubmodulo(submoduloId);
        return ResponseEntity.noContent().build();
    }
}
