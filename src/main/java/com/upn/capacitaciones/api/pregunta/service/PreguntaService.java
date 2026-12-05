package com.upn.capacitaciones.api.pregunta.service;

import com.upn.capacitaciones.api.pregunta.dto.GenerarPreguntasIaRequest;
import com.upn.capacitaciones.api.pregunta.dto.GenerarPreguntasIaResponse;
import com.upn.capacitaciones.api.pregunta.dto.PracticaModuloRequest;
import com.upn.capacitaciones.api.pregunta.dto.PracticaModuloResponse;
import com.upn.capacitaciones.api.pregunta.dto.PreguntaRequest;
import com.upn.capacitaciones.api.pregunta.dto.PreguntaResponse;

import java.util.List;

public interface PreguntaService {
    List<PreguntaResponse> listarPorCapacitacion(Long capacitacionId);
    List<PreguntaResponse> listarPorModulo(Long moduloId);
    PracticaModuloResponse verificarPracticaModulo(PracticaModuloRequest request);
    PreguntaResponse crear(PreguntaRequest request);
    List<PreguntaResponse> crearLote(List<PreguntaRequest> requests);
    GenerarPreguntasIaResponse generarConIa(GenerarPreguntasIaRequest request);
    PreguntaResponse actualizar(Long id, PreguntaRequest request);
    void eliminar(Long id);
}
