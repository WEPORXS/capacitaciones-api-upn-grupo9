package com.upn.capacitaciones.api.quiz.controller;

import com.upn.capacitaciones.api.quiz.dto.*;
import com.upn.capacitaciones.api.quiz.service.QuizSesionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Tag(
        name = "7. Quiz en Vivo (Kahoot)",
        description = "Salas en tiempo real con PIN/QR, temporizador de 10 s, puntaje por velocidad, podio y reportes"
)
@RestController
@RequestMapping("/api/v1/quiz")
@RequiredArgsConstructor
public class QuizSesionController {

    private final QuizSesionService quizSesionService;

    // =========================================================
    // ENDPOINTS DEL CREADOR / PROYECTOR (REQUIEREN JWT)
    // =========================================================

    @Operation(summary = "Crear una nueva sala de Quiz en Vivo (genera PIN único en estado LOBBY)")
    @PostMapping("/sesiones")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<QuizEstadoVivoDto> crearSesion(@RequestParam Long capacitacionId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(quizSesionService.crearSesion(capacitacionId));
    }

    @Operation(summary = "Iniciar la primera pregunta o avanzar a la siguiente (o al Podio Final)")
    @PostMapping("/sesiones/{pin}/siguiente")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<QuizEstadoVivoDto> siguientePregunta(@PathVariable String pin) {
        return ResponseEntity.ok(quizSesionService.iniciarOSiguientePregunta(pin));
    }

    @Operation(summary = "Cerrar manualmente la pregunta activa y revelar resultados/barras")
    @PostMapping("/sesiones/{pin}/mostrar-resultado")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<QuizEstadoVivoDto> mostrarResultado(@PathVariable String pin) {
        return ResponseEntity.ok(quizSesionService.mostrarResultadoPreguntaActual(pin));
    }

    @Operation(summary = "Finalizar la sesión de Quiz en Vivo")
    @PostMapping("/sesiones/{pin}/finalizar")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<QuizEstadoVivoDto> finalizar(@PathVariable String pin) {
        return ResponseEntity.ok(quizSesionService.finalizarSesion(pin));
    }

    @Operation(summary = "Listar historial de sesiones de Quiz en Vivo (opcionalmente filtrado por capacitación)")
    @GetMapping("/sesiones")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<List<QuizReporteSesionDto>> listarSesiones(
            @RequestParam(required = false) Long capacitacionId) {
        return ResponseEntity.ok(quizSesionService.listarSesiones(capacitacionId));
    }

    @Operation(summary = "Obtener analítica detallada de una sesión (ranking y aciertos por pregunta)")
    @GetMapping("/sesiones/{sesionId}/reporte")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<QuizReporteSesionDto> obtenerReporte(@PathVariable Long sesionId) {
        return ResponseEntity.ok(quizSesionService.obtenerReporteSesion(sesionId));
    }

    @Operation(summary = "Descargar reporte de sesión en formato Excel (.csv UTF-8)")
    @GetMapping("/sesiones/{sesionId}/reporte/csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<byte[]> descargarReporteCsv(@PathVariable Long sesionId) {
        String csv = quizSesionService.exportarReporteCsv(sesionId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"reporte-quiz-sesion-" + sesionId + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    // =========================================================
    // ENDPOINTS PÚBLICOS PARA ASISTENTES MÓVILES (SIN LOGIN JWT)
    // =========================================================

    @Operation(summary = "Consultar el estado en vivo de una sala mediante su PIN")
    @GetMapping("/public/sesiones/{pin}")
    public ResponseEntity<QuizEstadoVivoDto> obtenerEstadoPublico(@PathVariable String pin) {
        return ResponseEntity.ok(quizSesionService.obtenerEstadoPorPin(pin));
    }

    @Operation(summary = "Unirse a una sala de Quiz en Vivo con PIN y nombre completo (asigna avatar aleatorio)")
    @PostMapping("/public/unirse")
    public ResponseEntity<QuizUnirseResponse> unirse(@Valid @RequestBody QuizUnirseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(quizSesionService.unirsePorPin(request));
    }

    @Operation(summary = "Enviar respuesta de un participante móvil durante los 10 segundos activos")
    @PostMapping("/public/sesiones/{pin}/responder")
    public ResponseEntity<QuizResponderResponse> responder(
            @PathVariable String pin,
            @Valid @RequestBody QuizResponderRequest request) {
        return ResponseEntity.ok(quizSesionService.registrarRespuesta(pin, request));
    }
}
