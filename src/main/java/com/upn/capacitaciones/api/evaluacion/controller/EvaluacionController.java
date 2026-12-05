package com.upn.capacitaciones.api.evaluacion.controller;

import com.upn.capacitaciones.api.evaluacion.dto.EvaluacionRequest;
import com.upn.capacitaciones.api.evaluacion.dto.EvaluacionResponse;
import com.upn.capacitaciones.api.evaluacion.dto.ReporteCapacitacionResponse;
import com.upn.capacitaciones.api.evaluacion.service.EvaluacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Tag(
        name = "4. Evaluaciones y Calificaciones",
        description = "Calificación vigesimal automática (0 a 20), control de intento único, resultados agrupados por capacitación (incluye pendientes) y descarga de reportes CSV/Excel"
)
@RestController
@RequestMapping("/api/v1/evaluaciones")
@RequiredArgsConstructor
public class EvaluacionController {

    private final EvaluacionService evaluacionService;

    @Operation(
            summary = "Rendir evaluación y calcular nota vigesimal automática",
            description = "Evalúa las respuestas enviadas contra el banco del curso y persiste la calificación. Si el alumno ya rindió la capacitación, rechaza el segundo intento con HTTP 409 Conflict."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Evaluación calificada y registrada exitosamente"),
            @ApiResponse(responseCode = "400", description = "Solicitud inválida o respuestas vacías"),
            @ApiResponse(responseCode = "401", description = "Token JWT requerido"),
            @ApiResponse(responseCode = "404", description = "Capacitación o perfil no encontrado"),
            @ApiResponse(responseCode = "409", description = "Intento único ya registrado para este alumno y curso")
    })
    @PostMapping
    @PreAuthorize("hasAnyRole('ALUMNO', 'ADMIN', 'CREADOR')")
    public ResponseEntity<EvaluacionResponse> rendirEvaluacion(@Valid @RequestBody EvaluacionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(evaluacionService.rendirEvaluacion(request));
    }

    @Operation(
            summary = "Listar historial de calificaciones según el rol autenticado",
            description = "ADMIN visualiza todas las evaluaciones; CREADOR las de sus cursos; ALUMNO únicamente sus propias calificaciones."
    )
    @GetMapping
    @PreAuthorize("hasAnyRole('ALUMNO', 'ADMIN', 'CREADOR')")
    public ResponseEntity<List<EvaluacionResponse>> listarEvaluaciones() {
        return ResponseEntity.ok(evaluacionService.listarEvaluaciones());
    }

    @Operation(
            summary = "Listar calificaciones obtenidas en una capacitación específica",
            description = "Exclusivo para supervisión académica de roles ADMIN y CREADOR."
    )
    @GetMapping("/capacitacion/{capacitacionId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<List<EvaluacionResponse>> listarPorCapacitacion(
            @Parameter(description = "ID de la capacitación cuyas evaluaciones se consultan", example = "1")
            @PathVariable Long capacitacionId) {
        return ResponseEntity.ok(evaluacionService.listarPorCapacitacion(capacitacionId));
    }

    @Operation(
            summary = "Obtener resultados agrupados por capacitación (Evaluados, Promedio y Alumnos Pendientes)",
            description = "Exclusivo para ADMIN y CREADOR. Cruza los alumnos asignados (por grupo o cartera) contra quienes ya rindieron examen."
    )
    @GetMapping("/reporte-cursos")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<List<ReporteCapacitacionResponse>> obtenerReportePorCursos() {
        return ResponseEntity.ok(evaluacionService.obtenerReportePorCursos());
    }

    @Operation(
            summary = "Descargar reporte consolidado o de una capacitación en Excel (.csv UTF-8)",
            description = "Exclusivo para ADMIN y CREADOR. Incluye alumnos aprobados, desaprobados y pendientes."
    )
    @GetMapping("/reporte-cursos/csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<byte[]> descargarReporteCsv(
            @RequestParam(required = false) Long capacitacionId) {
        String csvContenido = evaluacionService.generarReporteCsv(capacitacionId);
        byte[] bytes = csvContenido.getBytes(StandardCharsets.UTF_8);

        String nombreArchivo = (capacitacionId != null)
                ? "Reporte_Capacitacion_" + capacitacionId + ".csv"
                : "Reporte_Consolidado_Capacitaciones.csv";

        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(nombreArchivo, StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(bytes);
    }
}
