package com.upn.capacitaciones.api.quiz.service;

import com.upn.capacitaciones.api.quiz.dto.*;

import java.util.List;

public interface QuizSesionService {

    QuizEstadoVivoDto crearSesion(Long capacitacionId);

    QuizEstadoVivoDto obtenerEstadoPorPin(String pin);

    QuizUnirseResponse unirsePorPin(QuizUnirseRequest request);

    QuizEstadoVivoDto iniciarOSiguientePregunta(String pin);

    QuizEstadoVivoDto mostrarResultadoPreguntaActual(String pin);

    QuizResponderResponse registrarRespuesta(String pin, QuizResponderRequest request);

    QuizEstadoVivoDto finalizarSesion(String pin);

    List<QuizReporteSesionDto> listarSesiones(Long capacitacionId);

    QuizReporteSesionDto obtenerReporteSesion(Long sesionId);

    String exportarReporteCsv(Long sesionId);
}
