package com.upn.capacitaciones.api.quiz.service.impl;

import com.upn.capacitaciones.api.capacitacion.entity.Capacitacion;
import com.upn.capacitaciones.api.capacitacion.repository.CapacitacionRepository;
import com.upn.capacitaciones.api.common.exception.ResourceNotFoundException;
import com.upn.capacitaciones.api.common.security.CurrentUserContext;
import com.upn.capacitaciones.api.common.security.RolesSistema;
import com.upn.capacitaciones.api.quiz.dto.QuizPreguntaRequest;
import com.upn.capacitaciones.api.quiz.dto.QuizPreguntaResponse;
import com.upn.capacitaciones.api.quiz.entity.QuizPregunta;
import com.upn.capacitaciones.api.quiz.repository.QuizPreguntaRepository;
import com.upn.capacitaciones.api.quiz.service.QuizPreguntaService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class QuizPreguntaServiceImpl implements QuizPreguntaService {

    private final QuizPreguntaRepository quizPreguntaRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final CurrentUserContext currentUserContext;

    @Override
    @Transactional(readOnly = true)
    public List<QuizPreguntaResponse> listarPorCapacitacion(Long capacitacionId) {
        Capacitacion cap = capacitacionRepository.findById(capacitacionId)
                .orElseThrow(() -> new ResourceNotFoundException("Capacitación no encontrada con ID: " + capacitacionId));
        validarPropiedadCurso(cap);

        return quizPreguntaRepository
                .findByCapacitacion_CapacitacionIdAndActivoTrueOrderByOrdenAscQuizPreguntaIdAsc(capacitacionId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public QuizPreguntaResponse crear(QuizPreguntaRequest request) {
        Capacitacion cap = capacitacionRepository.findById(request.getCapacitacionId())
                .orElseThrow(() -> new ResourceNotFoundException("Capacitación no encontrada con ID: " + request.getCapacitacionId()));
        validarPropiedadCurso(cap);
        validarOpcionesYRespuesta(request);

        int orden = request.getOrden() != null && request.getOrden() > 0
                ? request.getOrden()
                : (int) quizPreguntaRepository.countByCapacitacion_CapacitacionIdAndActivoTrue(cap.getCapacitacionId()) + 1;

        QuizPregunta entidad = QuizPregunta.builder()
                .capacitacion(cap)
                .enunciado(request.getEnunciado().trim())
                .imagenUrl(normalizarOpcional(request.getImagenUrl()))
                .cantidadOpciones(request.getCantidadOpciones())
                .opcionA(request.getOpcionA().trim())
                .opcionB(request.getOpcionB().trim())
                .opcionC(request.getCantidadOpciones() == 4 ? request.getOpcionC().trim() : null)
                .opcionD(request.getCantidadOpciones() == 4 ? request.getOpcionD().trim() : null)
                .respuestaCorrecta(request.getRespuestaCorrecta().trim().toUpperCase())
                .tiempoSegundos(request.getTiempoSegundos() != null ? request.getTiempoSegundos() : 10)
                .orden(orden)
                .activo(true)
                .build();

        return toResponse(quizPreguntaRepository.save(entidad));
    }

    @Override
    @Transactional
    public QuizPreguntaResponse actualizar(Long quizPreguntaId, QuizPreguntaRequest request) {
        QuizPregunta entidad = quizPreguntaRepository.findById(quizPreguntaId)
                .orElseThrow(() -> new ResourceNotFoundException("Pregunta de quiz no encontrada con ID: " + quizPreguntaId));
        validarPropiedadCurso(entidad.getCapacitacion());
        validarOpcionesYRespuesta(request);

        entidad.setEnunciado(request.getEnunciado().trim());
        entidad.setImagenUrl(normalizarOpcional(request.getImagenUrl()));
        entidad.setCantidadOpciones(request.getCantidadOpciones());
        entidad.setOpcionA(request.getOpcionA().trim());
        entidad.setOpcionB(request.getOpcionB().trim());
        entidad.setOpcionC(request.getCantidadOpciones() == 4 ? request.getOpcionC().trim() : null);
        entidad.setOpcionD(request.getCantidadOpciones() == 4 ? request.getOpcionD().trim() : null);
        entidad.setRespuestaCorrecta(request.getRespuestaCorrecta().trim().toUpperCase());
        if (request.getTiempoSegundos() != null) {
            entidad.setTiempoSegundos(request.getTiempoSegundos());
        }
        if (request.getOrden() != null && request.getOrden() > 0) {
            entidad.setOrden(request.getOrden());
        }

        return toResponse(quizPreguntaRepository.save(entidad));
    }

    @Override
    @Transactional
    public void eliminar(Long quizPreguntaId) {
        QuizPregunta entidad = quizPreguntaRepository.findById(quizPreguntaId)
                .orElseThrow(() -> new ResourceNotFoundException("Pregunta de quiz no encontrada con ID: " + quizPreguntaId));
        validarPropiedadCurso(entidad.getCapacitacion());

        entidad.setActivo(false);
        quizPreguntaRepository.save(entidad);
    }

    private void validarOpcionesYRespuesta(QuizPreguntaRequest req) {
        int cant = req.getCantidadOpciones() != null ? req.getCantidadOpciones() : 4;
        if (cant != 2 && cant != 4) {
            throw new IllegalArgumentException("La cantidad de opciones debe ser exactamente 2 o 4.");
        }
        String resp = req.getRespuestaCorrecta().trim().toUpperCase();
        if (cant == 2 && !resp.equals("A") && !resp.equals("B")) {
            throw new IllegalArgumentException("Para preguntas de 2 opciones, la respuesta correcta debe ser A o B.");
        }
        if (cant == 4) {
            if (req.getOpcionC() == null || req.getOpcionC().isBlank() || req.getOpcionD() == null || req.getOpcionD().isBlank()) {
                throw new IllegalArgumentException("Para preguntas de 4 opciones, las opciones C y D son obligatorias.");
            }
        }
    }

    private String normalizarOpcional(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }

    private void validarPropiedadCurso(Capacitacion cap) {
        try {
            String rol = currentUserContext.getRol();
            Long miId = currentUserContext.getPerfilId();
            if (RolesSistema.CREADOR.equals(rol) && miId != null) {
                if (cap.getCreador() == null || !miId.equals(cap.getCreador().getPerfilId())) {
                    throw new AccessDeniedException("Solo puede gestionar preguntas del quiz de sus propias capacitaciones.");
                }
            }
        } catch (AccessDeniedException ex) {
            throw ex;
        } catch (Exception ignored) {
        }
    }

    private QuizPreguntaResponse toResponse(QuizPregunta p) {
        return QuizPreguntaResponse.builder()
                .quizPreguntaId(p.getQuizPreguntaId())
                .capacitacionId(p.getCapacitacion().getCapacitacionId())
                .enunciado(p.getEnunciado())
                .imagenUrl(p.getImagenUrl())
                .cantidadOpciones(p.getCantidadOpciones())
                .opcionA(p.getOpcionA())
                .opcionB(p.getOpcionB())
                .opcionC(p.getOpcionC())
                .opcionD(p.getOpcionD())
                .respuestaCorrecta(p.getRespuestaCorrecta())
                .tiempoSegundos(p.getTiempoSegundos())
                .orden(p.getOrden())
                .activo(p.getActivo())
                .build();
    }
}
