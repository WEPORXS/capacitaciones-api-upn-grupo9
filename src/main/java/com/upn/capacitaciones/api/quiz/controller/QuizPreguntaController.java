package com.upn.capacitaciones.api.quiz.controller;

import com.upn.capacitaciones.api.quiz.dto.QuizPreguntaRequest;
import com.upn.capacitaciones.api.quiz.dto.QuizPreguntaResponse;
import com.upn.capacitaciones.api.quiz.service.QuizPreguntaService;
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
        name = "7. Quiz en Vivo (Kahoot)",
        description = "CRUD de preguntas interactivas (2 o 4 opciones con imagen opcional) asociadas a una capacitación"
)
@RestController
@RequestMapping("/api/v1/quiz/preguntas")
@RequiredArgsConstructor
public class QuizPreguntaController {

    private final QuizPreguntaService quizPreguntaService;

    @Operation(summary = "Listar preguntas activas del Quiz en Vivo de una capacitación")
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<List<QuizPreguntaResponse>> listar(@RequestParam Long capacitacionId) {
        return ResponseEntity.ok(quizPreguntaService.listarPorCapacitacion(capacitacionId));
    }

    @Operation(summary = "Crear una pregunta para el Quiz en Vivo (2 o 4 alternativas + imagen opcional)")
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<QuizPreguntaResponse> crear(@Valid @RequestBody QuizPreguntaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(quizPreguntaService.crear(request));
    }

    @Operation(summary = "Actualizar una pregunta existente del Quiz en Vivo")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<QuizPreguntaResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody QuizPreguntaRequest request) {
        return ResponseEntity.ok(quizPreguntaService.actualizar(id, request));
    }

    @Operation(summary = "Eliminar (desactivar) una pregunta del Quiz en Vivo")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        quizPreguntaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
