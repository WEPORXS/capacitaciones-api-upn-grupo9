package com.upn.capacitaciones.api.capacitacion.controller;

import com.upn.capacitaciones.api.capacitacion.dto.CapacitacionRequest;
import com.upn.capacitaciones.api.capacitacion.dto.CapacitacionResponse;
import com.upn.capacitaciones.api.capacitacion.entity.Auditoria;
import com.upn.capacitaciones.api.capacitacion.service.CapacitacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Tag(
        name = "2. Capacitaciones",
        description = "Gestión CRUD, paginación del servidor (Pageable), consultas JPQL parametrizadas (@Param) y operaciones transaccionales (@Transactional)"
)
@RestController
@RequestMapping("/api/v1/capacitaciones")
@RequiredArgsConstructor
public class CapacitacionController {

    private final CapacitacionService capacitacionService;

    @Operation(
            summary = "Listar todas las capacitaciones activas",
            description = "Requiere JWT válido con rol ADMIN, CREADOR o ALUMNO."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de capacitaciones obtenido correctamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado (Token JWT requerido)")
    })
    @GetMapping
    public ResponseEntity<List<CapacitacionResponse>> listar() {
        return ResponseEntity.ok(capacitacionService.listar());
    }

    @Operation(
            summary = "Listar capacitaciones paginadas con filtro JPQL (@Param)",
            description = "Retorna una página acotada (Page<CapacitacionResponse>) filtrada por texto y nivel con orden determinista. Roles permitidos: ADMIN, CREADOR, ALUMNO."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Consulta paginada correcta"),
            @ApiResponse(responseCode = "400", description = "Paginación fuera de rango (page < 0 o size fuera de 1..100)"),
            @ApiResponse(responseCode = "401", description = "No autenticado (Token JWT requerido)")
    })
    @GetMapping("/paginado")
    public ResponseEntity<Page<CapacitacionResponse>> listarPaginado(
            @Parameter(description = "Índice de página basado en cero (>= 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Cantidad de registros por página (1 a 100)", example = "6")
            @RequestParam(defaultValue = "6") int size,
            @Parameter(description = "Texto libre para filtrar por código, título o tema (:texto)", example = "seguridad")
            @RequestParam(defaultValue = "") String texto,
            @Parameter(description = "Nivel académico (TODOS, BASICO, INTERMEDIO, AVANZADO)", example = "TODOS")
            @RequestParam(defaultValue = "TODOS") String nivel,
            @Parameter(description = "Campo de ordenamiento permitido (codigo, titulo, nivel, notaMinima)", example = "codigo")
            @RequestParam(defaultValue = "codigo") String sort) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Paginación fuera de rango");
        }
        return ResponseEntity.ok(capacitacionService.listarPaginado(page, size, texto, nivel, sort));
    }

    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @Operation(
            summary = "Consultar bitácora de auditoría de capacitaciones",
            description = "Retorna en orden cronológico descendente los eventos transaccionales registrados en la tabla auditoria."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Bitácora de auditoría obtenida"),
            @ApiResponse(responseCode = "401", description = "Token JWT requerido")
    })
    @GetMapping("/auditoria")
    public ResponseEntity<List<Auditoria>> listarAuditorias() {
        return ResponseEntity.ok(capacitacionService.listarAuditorias());
    }

    @Operation(
            summary = "Obtener detalle de una capacitación por su ID",
            description = "Requiere JWT válido con rol ADMIN, CREADOR o ALUMNO."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Capacitación encontrada"),
            @ApiResponse(responseCode = "401", description = "Token JWT requerido"),
            @ApiResponse(responseCode = "404", description = "Capacitación no encontrada")
    })
    @GetMapping("/{id}")
    public ResponseEntity<CapacitacionResponse> obtenerPorId(
            @Parameter(description = "Identificador único de la capacitación", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(capacitacionService.obtenerPorId(id));
    }

    @Operation(
            summary = "Registrar nueva capacitación con auditoría transaccional (@Transactional)",
            description = "Persiste de forma atómica la entidad Capacitación y su evento en la bitácora de Auditoría. Roles permitidos: ADMIN y CREADOR."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Capacitación y auditoría confirmadas (COMMIT)"),
            @ApiResponse(responseCode = "400", description = "Error de validación de entrada (@Valid)"),
            @ApiResponse(responseCode = "401", description = "Token JWT requerido"),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente (Solo ADMIN o CREADOR)"),
            @ApiResponse(responseCode = "409", description = "Código de capacitación activo duplicado")
    })
    @PostMapping
    public ResponseEntity<CapacitacionResponse> crear(@Valid @RequestBody CapacitacionRequest request) {
        CapacitacionResponse creada = capacitacionService.crear(request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creada.getCapacitacionId())
                .toUri();

        return ResponseEntity.created(location).body(creada);
    }

    @Operation(
            summary = "Actualizar una capacitación existente por su ID",
            description = "Actualiza los datos del curso y registra el evento en auditoría. Roles permitidos: ADMIN y CREADOR."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Capacitación actualizada correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos"),
            @ApiResponse(responseCode = "401", description = "Token JWT requerido"),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente (Solo ADMIN o CREADOR)"),
            @ApiResponse(responseCode = "404", description = "Capacitación no encontrada")
    })
    @PutMapping("/{id}")
    public ResponseEntity<CapacitacionResponse> actualizar(
            @Parameter(description = "ID de la capacitación a modificar", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody CapacitacionRequest request) {
        return ResponseEntity.ok(capacitacionService.actualizar(id, request));
    }

    @Operation(
            summary = "Aplicar baja lógica a una capacitación por su ID",
            description = "Marca el curso como inactivo (activo = false) conservando trazabilidad histórica. Roles permitidos: ADMIN y CREADOR."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Baja lógica aplicada sin contenido adicional"),
            @ApiResponse(responseCode = "401", description = "Token JWT requerido"),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente (Solo ADMIN o CREADOR)"),
            @ApiResponse(responseCode = "404", description = "Capacitación no encontrada")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @Parameter(description = "ID de la capacitación a dar de baja", example = "1")
            @PathVariable Long id) {
        capacitacionService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
