package com.upn.capacitaciones.api.pregunta.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upn.capacitaciones.api.capacitacion.entity.Capacitacion;
import com.upn.capacitaciones.api.capacitacion.repository.CapacitacionRepository;
import com.upn.capacitaciones.api.common.exception.ResourceNotFoundException;
import com.upn.capacitaciones.api.common.security.CurrentUserContext;
import com.upn.capacitaciones.api.common.security.RolesSistema;
import com.upn.capacitaciones.api.modulo.entity.Modulo;
import com.upn.capacitaciones.api.modulo.entity.Submodulo;
import com.upn.capacitaciones.api.modulo.repository.ModuloRepository;
import com.upn.capacitaciones.api.modulo.repository.SubmoduloRepository;
import com.upn.capacitaciones.api.pregunta.dto.*;
import com.upn.capacitaciones.api.pregunta.entity.Pregunta;
import com.upn.capacitaciones.api.pregunta.repository.PreguntaRepository;
import com.upn.capacitaciones.api.pregunta.service.PreguntaService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PreguntaServiceImpl implements PreguntaService {

    private final PreguntaRepository preguntaRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final ModuloRepository moduloRepository;
    private final SubmoduloRepository submoduloRepository;
    private final CurrentUserContext currentUserContext;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${app.gemini.model:gemini-3.5-flash-lite}")
    private String geminiModel;

    @Override
    @Transactional(readOnly = true)
    public List<PreguntaResponse> listarPorCapacitacion(Long capacitacionId) {
        Capacitacion capacitacion = capacitacionRepository.findById(capacitacionId)
                .orElseThrow(() -> new ResourceNotFoundException("Capacitación no encontrada con ID: " + capacitacionId));
        validarPropiedadCurso(capacitacion);
        return preguntaRepository.findByCapacitacion_CapacitacionIdAndModuloIsNullAndActivoTrue(capacitacionId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PreguntaResponse> listarPorModulo(Long moduloId) {
        Modulo modulo = moduloRepository.findById(moduloId)
                .orElseThrow(() -> new ResourceNotFoundException("Módulo no encontrado con ID: " + moduloId));
        validarPropiedadCurso(modulo.getCapacitacion());
        return preguntaRepository.findByModulo_ModuloIdAndActivoTrue(moduloId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PracticaModuloResponse verificarPracticaModulo(PracticaModuloRequest request) {
        Modulo modulo = moduloRepository.findById(request.getModuloId())
                .orElseThrow(() -> new ResourceNotFoundException("Módulo no encontrado con ID: " + request.getModuloId()));

        List<Pregunta> preguntas = preguntaRepository.findByModulo_ModuloIdAndActivoTrue(modulo.getModuloId());
        if (preguntas.isEmpty()) {
            throw new ResourceNotFoundException("Este módulo aún no tiene preguntas de práctica configuradas");
        }

        int aciertos = 0;
        Map<Long, PracticaModuloResponse.DetallePracticaPregunta> detalle = new LinkedHashMap<>();

        for (Pregunta p : preguntas) {
            String marcada = request.getRespuestas().get(p.getPreguntaId());
            boolean ok = marcada != null && p.getRespuestaCorrecta().equalsIgnoreCase(marcada.trim());
            if (ok) {
                aciertos++;
            }
            detalle.put(p.getPreguntaId(), PracticaModuloResponse.DetallePracticaPregunta.builder()
                    .acertada(ok)
                    .respuestaMarcada(marcada)
                    .respuestaCorrecta(p.getRespuestaCorrecta())
                    .justificacion(p.getJustificacion())
                    .build());
        }

        double porcentaje = Math.round(((aciertos * 100.0) / preguntas.size()) * 10.0) / 10.0;

        return PracticaModuloResponse.builder()
                .moduloId(modulo.getModuloId())
                .totalPreguntas(preguntas.size())
                .aciertos(aciertos)
                .porcentaje(porcentaje)
                .detallePorPregunta(detalle)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public GenerarPreguntasIaResponse generarConIa(GenerarPreguntasIaRequest request) {
        if (geminiApiKey == null || geminiApiKey.isBlank()) {
            throw new IllegalArgumentException(
                    "Falta configurar la clave de Google Gemini API en application.properties (app.gemini.api-key=TU_CLAVE) o en la variable de entorno GEMINI_API_KEY."
            );
        }

        Capacitacion capacitacion = capacitacionRepository.findById(request.getCapacitacionId())
                .orElseThrow(() -> new ResourceNotFoundException("Capacitación no encontrada con ID: " + request.getCapacitacionId()));
        validarPropiedadCurso(capacitacion);

        Modulo moduloObjetivo = null;
        if (request.getModuloId() != null) {
            moduloObjetivo = moduloRepository.findById(request.getModuloId())
                    .orElseThrow(() -> new ResourceNotFoundException("Módulo no encontrado con ID: " + request.getModuloId()));
            if (!moduloObjetivo.getCapacitacion().getCapacitacionId().equals(capacitacion.getCapacitacionId())) {
                throw new IllegalArgumentException("El módulo indicado no pertenece a esta capacitación");
            }
        }

        String destinoDescripcion = (moduloObjetivo != null)
                ? "Práctica del módulo: " + moduloObjetivo.getTitulo()
                : "Examen Final del curso: " + capacitacion.getTitulo();

        String textoFuente = construirTextoFuente(capacitacion, moduloObjetivo, request.getTextoResumen());

        String prompt = """
                Eres un especialista en diseño instruccional corporativo para la plataforma SHOHÍN.
                Con base EXCLUSIVAMENTE en el siguiente contenido de capacitación, genera exactamente %d preguntas de opción múltiple en español.
                Destino: %s.
                Nivel del curso: %s.

                Reglas obligatorias:
                1. Cada pregunta debe tener 4 alternativas claras y plausibles (opcionA, opcionB, opcionC, opcionD).
                2. "respuestaCorrecta" debe ser exactamente una letra mayúscula: "A", "B", "C" o "D".
                3. Incluye una "justificacion" breve y técnica (1 a 2 líneas) explicando por qué es correcta.
                4. Devuelve ÚNICAMENTE un arreglo JSON válido (sin markdown, sin ```json) con esta estructura exacta:
                [
                  {
                    "enunciado": "...",
                    "opcionA": "...",
                    "opcionB": "...",
                    "opcionC": "...",
                    "opcionD": "...",
                    "respuestaCorrecta": "A",
                    "justificacion": "..."
                  }
                ]

                CONTENIDO BASE:
                %s
                """.formatted(
                request.getCantidad(),
                destinoDescripcion,
                capacitacion.getNivel() != null ? capacitacion.getNivel() : "INTERMEDIO",
                textoFuente
        );

        List<PreguntaBorradorIaDto> generadas = invocarGeminiApi(prompt);

        return GenerarPreguntasIaResponse.builder()
                .capacitacionId(capacitacion.getCapacitacionId())
                .moduloId(moduloObjetivo != null ? moduloObjetivo.getModuloId() : null)
                .destinoDescripcion(destinoDescripcion)
                .preguntas(generadas)
                .build();
    }

    private String construirTextoFuente(Capacitacion cap, Modulo moduloObjetivo, String resumenManual) {
        if (resumenManual != null && !resumenManual.isBlank()) {
            return resumenManual.trim();
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Curso: ").append(cap.getTitulo()).append('\n');
        if (cap.getTemaPrompt() != null && !cap.getTemaPrompt().isBlank()) {
            sb.append("Objetivo: ").append(cap.getTemaPrompt()).append('\n');
        }
        if (cap.getContenidoResumen() != null && !cap.getContenidoResumen().isBlank()) {
            String resumenLimpio = cap.getContenidoResumen()
                    .replaceAll("\\[ASIGNADO:[^\\]]+\\]", "")
                    .replaceAll("\\[VIDEO:[^\\]]+\\]", "")
                    .trim();
            if (!resumenLimpio.isBlank()) {
                sb.append("Resumen general: ").append(resumenLimpio).append('\n');
            }
        }

        List<Modulo> modulos = (moduloObjetivo != null)
                ? List.of(moduloObjetivo)
                : moduloRepository.findByCapacitacion_CapacitacionIdAndActivoTrueOrderByOrdenAscModuloIdAsc(cap.getCapacitacionId());

        for (Modulo mod : modulos) {
            sb.append("\nMódulo: ").append(mod.getTitulo()).append('\n');
            List<Submodulo> subs = submoduloRepository
                    .findByModulo_ModuloIdAndSubmoduloPadreIsNullAndActivoTrueOrderByOrdenAscSubmoduloIdAsc(mod.getModuloId());
            for (Submodulo s : subs) {
                agregarSubmoduloATexto(sb, s);
                List<Submodulo> hijos = submoduloRepository
                        .findBySubmoduloPadre_SubmoduloIdAndActivoTrueOrderByOrdenAscSubmoduloIdAsc(s.getSubmoduloId());
                for (Submodulo h : hijos) {
                    agregarSubmoduloATexto(sb, h);
                }
            }
        }

        String resultado = sb.toString().trim();
        // Acotamos a ~18,000 caracteres para mantener respuestas rápidas en Gemini
        return resultado.length() > 18000 ? resultado.substring(0, 18000) : resultado;
    }

    private void agregarSubmoduloATexto(StringBuilder sb, Submodulo s) {
        sb.append("- ").append(s.getTitulo());
        if (s.getContenido() != null && !s.getContenido().isBlank()) {
            String plano = s.getContenido()
                    .replaceAll("<[^>]+>", " ")
                    .replaceAll("&nbsp;", " ")
                    .replaceAll("\\s+", " ")
                    .trim();
            if (!plano.isBlank()) {
                sb.append(": ").append(plano);
            }
        }
        sb.append('\n');
    }

    private List<PreguntaBorradorIaDto> invocarGeminiApi(String prompt) {
        Map<String, Object> body = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                ),
                "generationConfig", Map.of(
                        "temperature", 0.35,
                        "responseMimeType", "application/json"
                )
        );

        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + geminiModel + ":generateContent?key=" + geminiApiKey.trim();

        String rawResponse;
        try {
            RestClient restClient = RestClient.create();
            rawResponse = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
        } catch (Exception ex) {
            throw new IllegalArgumentException("No se pudo conectar con Google Gemini API. Verifique su clave API y conexión a internet. Detalle: " + ex.getMessage());
        }

        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
            String jsonTexto = textNode.asText("").trim();

            if (jsonTexto.startsWith("```")) {
                jsonTexto = jsonTexto.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "").trim();
            }

            List<PreguntaBorradorIaDto> lista = objectMapper.readValue(jsonTexto, new TypeReference<>() {});
            for (PreguntaBorradorIaDto p : lista) {
                if (p.getRespuestaCorrecta() == null || !p.getRespuestaCorrecta().trim().matches("^[ABCDabcd]$")) {
                    p.setRespuestaCorrecta("A");
                } else {
                    p.setRespuestaCorrecta(p.getRespuestaCorrecta().trim().toUpperCase());
                }
            }
            return lista;
        } catch (Exception ex) {
            throw new IllegalArgumentException("La IA respondió en un formato inesperado. Intente nuevamente con un texto más claro.");
        }
    }

    @Override
    @Transactional
    public PreguntaResponse crear(PreguntaRequest request) {
        Capacitacion capacitacion = capacitacionRepository.findById(request.getCapacitacionId())
                .orElseThrow(() -> new ResourceNotFoundException("Capacitación no encontrada con ID: " + request.getCapacitacionId()));

        validarPropiedadCurso(capacitacion);

        Modulo modulo = null;
        if (request.getModuloId() != null) {
            modulo = moduloRepository.findById(request.getModuloId())
                    .orElseThrow(() -> new ResourceNotFoundException("Módulo no encontrado con ID: " + request.getModuloId()));
        }

        Pregunta pregunta = Pregunta.builder()
                .capacitacion(capacitacion)
                .modulo(modulo)
                .enunciado(request.getEnunciado())
                .opcionA(request.getOpcionA())
                .opcionB(request.getOpcionB())
                .opcionC(request.getOpcionC())
                .opcionD(request.getOpcionD())
                .respuestaCorrecta(request.getRespuestaCorrecta().toUpperCase())
                .justificacion(request.getJustificacion())
                .activo(true)
                .build();

        return toResponse(preguntaRepository.save(pregunta));
    }

    @Override
    @Transactional
    public List<PreguntaResponse> crearLote(List<PreguntaRequest> requests) {
        return requests.stream()
                .map(this::crear)
                .toList();
    }

    @Override
    @Transactional
    public PreguntaResponse actualizar(Long id, PreguntaRequest request) {
        Pregunta pregunta = preguntaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pregunta no encontrada con ID: " + id));

        validarPropiedadCurso(pregunta.getCapacitacion());

        pregunta.setEnunciado(request.getEnunciado());
        pregunta.setOpcionA(request.getOpcionA());
        pregunta.setOpcionB(request.getOpcionB());
        pregunta.setOpcionC(request.getOpcionC());
        pregunta.setOpcionD(request.getOpcionD());
        pregunta.setRespuestaCorrecta(request.getRespuestaCorrecta().toUpperCase());
        pregunta.setJustificacion(request.getJustificacion());

        return toResponse(preguntaRepository.save(pregunta));
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Pregunta pregunta = preguntaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pregunta no encontrada con ID: " + id));

        validarPropiedadCurso(pregunta.getCapacitacion());

        pregunta.setActivo(false);
        preguntaRepository.save(pregunta);
    }

    private void validarPropiedadCurso(Capacitacion cap) {
        try {
            String rol = currentUserContext.getRol();
            Long miId = currentUserContext.getPerfilId();
            if (RolesSistema.CREADOR.equals(rol) && miId != null) {
                if (cap.getCreador() == null || !miId.equals(cap.getCreador().getPerfilId())) {
                    throw new AccessDeniedException("Solo puede gestionar preguntas de sus propias capacitaciones");
                }
            }
        } catch (AccessDeniedException ex) {
            throw ex;
        } catch (Exception ignored) {
        }
    }

    private PreguntaResponse toResponse(Pregunta p) {
        return PreguntaResponse.builder()
                .preguntaId(p.getPreguntaId())
                .capacitacionId(p.getCapacitacion().getCapacitacionId())
                .moduloId(p.getModulo() != null ? p.getModulo().getModuloId() : null)
                .enunciado(p.getEnunciado())
                .opcionA(p.getOpcionA())
                .opcionB(p.getOpcionB())
                .opcionC(p.getOpcionC())
                .opcionD(p.getOpcionD())
                .justificacion(p.getJustificacion())
                .activo(p.getActivo())
                .build();
    }
}
