package com.upn.capacitaciones.api.quiz.service;

import com.upn.capacitaciones.api.quiz.dto.QuizPreguntaRequest;
import com.upn.capacitaciones.api.quiz.dto.QuizPreguntaResponse;

import java.util.List;

public interface QuizPreguntaService {

    List<QuizPreguntaResponse> listarPorCapacitacion(Long capacitacionId);

    QuizPreguntaResponse crear(QuizPreguntaRequest request);

    QuizPreguntaResponse actualizar(Long quizPreguntaId, QuizPreguntaRequest request);

    void eliminar(Long quizPreguntaId);
}
