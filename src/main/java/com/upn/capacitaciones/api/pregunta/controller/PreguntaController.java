package com.upn.capacitaciones.api.pregunta.controller;

import com.upn.capacitaciones.api.pregunta.dto.GenerarPreguntasIaRequest;
import com.upn.capacitaciones.api.pregunta.dto.GenerarPreguntasIaResponse;
import com.upn.capacitaciones.api.pregunta.dto.PracticaModuloRequest;
import com.upn.capacitaciones.api.pregunta.dto.PracticaModuloResponse;
import com.upn.capacitaciones.api.pregunta.dto.PreguntaRequest;
import com.upn.capacitaciones.api.pregunta.dto.PreguntaResponse;
import com.upn.capacitaciones.api.pregunta.service.PreguntaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(
        name = "3. Banco de Preguntas",
        description = "Gestión de preguntas para el Examen Final del curso (moduloId = null), prácticas por módulo y generación asistida con IA (Gemini)"
)
@RestController
@RequestMapping("/api/v1/preguntas")
@RequiredArgsConstructor
public class PreguntaController {

    private final PreguntaService preguntaService;

    @Operation(summary = "Listar preguntas activas (del Examen Final o de un módulo específico si se envía moduloId)")
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR', 'ALUMNO')")
    public ResponseEntity<List<PreguntaResponse>> listarPorCapacitacion(
            @Parameter(description = "ID de la capacitación", example = "1")
            @RequestParam(required = false) Long capacitacionId,
            @Parameter(description = "ID opcional del módulo para consultar su práctica", example = "1")
            @RequestParam(required = false) Long moduloId) {
        if (moduloId != null) {
            return ResponseEntity.ok(preguntaService.listarPorModulo(moduloId));
        }
        return ResponseEntity.ok(preguntaService.listarPorCapacitacion(capacitacionId));
    }

    @Operation(summary = "Comprobar respuestas de una práctica formativa de módulo sin afectar la nota final")
    @PostMapping("/verificar-practica")
    @PreAuthorize("hasAnyRole('ALUMNO', 'ADMIN', 'CREADOR')")
    public ResponseEntity<PracticaModuloResponse> verificarPractica(@Valid @RequestBody PracticaModuloRequest request) {
        return ResponseEntity.ok(preguntaService.verificarPracticaModulo(request));
    }

    @Operation(summary = "Generar borradores de preguntas con Google Gemini IA (por módulo o para Examen Final)")
    @PostMapping("/generar-ia")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<GenerarPreguntasIaResponse> generarConIa(@Valid @RequestBody GenerarPreguntasIaRequest request) {
        return ResponseEntity.ok(preguntaService.generarConIa(request));
    }

    @Operation(summary = "Registrar una nueva pregunta (en el Examen Final o en la Práctica de un Módulo)")
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<PreguntaResponse> crear(@Valid @RequestBody PreguntaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(preguntaService.crear(request));
    }

    @Operation(summary = "Registrar un lote de preguntas aprobadas (ej. generadas con IA)")
    @PostMapping("/lote")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<List<PreguntaResponse>> crearLote(@Valid @RequestBody List<PreguntaRequest> requests) {
        return ResponseEntity.status(HttpStatus.CREATED).body(preguntaService.crearLote(requests));
    }

    @Operation(summary = "Actualizar una pregunta existente")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<PreguntaResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody PreguntaRequest request) {
        return ResponseEntity.ok(preguntaService.actualizar(id, request));
    }

    @Operation(summary = "Dar de baja lógica a una pregunta")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        preguntaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
