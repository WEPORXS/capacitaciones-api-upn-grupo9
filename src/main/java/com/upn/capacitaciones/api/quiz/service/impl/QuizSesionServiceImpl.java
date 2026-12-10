package com.upn.capacitaciones.api.quiz.service.impl;

import com.upn.capacitaciones.api.capacitacion.entity.Capacitacion;
import com.upn.capacitaciones.api.capacitacion.repository.CapacitacionRepository;
import com.upn.capacitaciones.api.common.exception.ResourceNotFoundException;
import com.upn.capacitaciones.api.common.security.CurrentUserContext;
import com.upn.capacitaciones.api.common.security.RolesSistema;
import com.upn.capacitaciones.api.perfil.entity.Perfil;
import com.upn.capacitaciones.api.perfil.repository.PerfilRepository;
import com.upn.capacitaciones.api.quiz.dto.*;
import com.upn.capacitaciones.api.quiz.entity.*;
import com.upn.capacitaciones.api.quiz.repository.*;
import com.upn.capacitaciones.api.quiz.service.QuizSesionService;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;

@Service
@RequiredArgsConstructor
public class QuizSesionServiceImpl implements QuizSesionService {

    private static final List<String> AVATARES = List.of(
            "astronaut", "fox", "owl", "panda", "robot", "cat",
            "lion", "koala", "penguin", "dragon", "unicorn", "tiger"
    );
    private static final long TOLERANCIA_RED_MS = 1500L;
    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final QuizSesionRepository sesionRepository;
    private final QuizPreguntaRepository preguntaRepository;
    private final QuizParticipanteRepository participanteRepository;
    private final QuizRespuestaRepository respuestaRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final PerfilRepository perfilRepository;
    private final CurrentUserContext currentUserContext;
    private final SimpMessagingTemplate messagingTemplate;
    private final TransactionTemplate transactionTemplate;

    private final SecureRandom random = new SecureRandom();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
    private final ConcurrentHashMap<String, ScheduledFuture<?>> timersActivos = new ConcurrentHashMap<>();

    @PreDestroy
    public void apagarScheduler() {
        timersActivos.values().forEach(f -> f.cancel(false));
        timersActivos.clear();
        scheduler.shutdownNow();
    }

    @Override
    @Transactional
    public QuizEstadoVivoDto crearSesion(Long capacitacionId) {
        Capacitacion cap = capacitacionRepository.findById(capacitacionId)
                .orElseThrow(() -> new ResourceNotFoundException("Capacitación no encontrada con ID: " + capacitacionId));
        validarPropiedadCurso(cap);

        long totalPreguntas = preguntaRepository.countByCapacitacion_CapacitacionIdAndActivoTrue(capacitacionId);
        if (totalPreguntas == 0) {
            throw new IllegalArgumentException("Agregue al menos una pregunta al Quiz antes de iniciar una sala en vivo.");
        }

        Perfil creador = null;
        try {
            Long miId = currentUserContext.getPerfilId();
            if (miId != null) {
                creador = perfilRepository.findById(miId).orElse(null);
            }
        } catch (Exception ignored) {
        }

        QuizSesion sesion = QuizSesion.builder()
                .capacitacion(cap)
                .creador(creador)
                .pin(generarPinUnico())
                .estado(EstadoQuizSesion.LOBBY)
                .preguntaActualIdx(-1)
                .fechaCreacion(LocalDateTime.now())
                .build();

        sesion = sesionRepository.save(sesion);
        return construirEstadoVivo(sesion);
    }

    @Override
    @Transactional(readOnly = true)
    public QuizEstadoVivoDto obtenerEstadoPorPin(String pin) {
        QuizSesion sesion = buscarSesionPorPin(pin);
        return construirEstadoVivo(sesion);
    }

    @Override
    @Transactional
    public QuizUnirseResponse unirsePorPin(QuizUnirseRequest request) {
        String pinLimpio = request.getPin().trim();
        QuizSesion sesion = buscarSesionPorPin(pinLimpio);

        if (sesion.getEstado() == EstadoQuizSesion.FINALIZADA || sesion.getEstado() == EstadoQuizSesion.PODIO_FINAL) {
            throw new IllegalArgumentException("Esta sesión de Quiz ya finalizó.");
        }

        // Reconexión si el móvil envió su token previo
        if (request.getTokenJugador() != null && !request.getTokenJugador().isBlank()) {
            Optional<QuizParticipante> existente = participanteRepository.findByTokenJugador(request.getTokenJugador().trim());
            if (existente.isPresent() && existente.get().getSesion().getQuizSesionId().equals(sesion.getQuizSesionId())) {
                QuizParticipante p = existente.get();
                return QuizUnirseResponse.builder()
                        .sesionId(sesion.getQuizSesionId())
                        .pin(sesion.getPin())
                        .participanteId(p.getQuizParticipanteId())
                        .nombreCompleto(p.getNombreCompleto())
                        .avatarId(p.getAvatarId())
                        .tokenJugador(p.getTokenJugador())
                        .estadoActual(construirEstadoVivo(sesion))
                        .build();
            }
        }

        String avatarAleatorio = AVATARES.get(random.nextInt(AVATARES.size()));
        String token = UUID.randomUUID().toString().replace("-", "");

        QuizParticipante participante = QuizParticipante.builder()
                .sesion(sesion)
                .nombreCompleto(request.getNombreCompleto().trim())
                .avatarId(avatarAleatorio)
                .puntajeTotal(0)
                .tokenJugador(token)
                .fechaUnion(LocalDateTime.now())
                .build();

        participante = participanteRepository.save(participante);

        QuizEstadoVivoDto estado = construirEstadoVivo(sesion);
        emitirEstado(sesion.getPin(), estado);

        return QuizUnirseResponse.builder()
                .sesionId(sesion.getQuizSesionId())
                .pin(sesion.getPin())
                .participanteId(participante.getQuizParticipanteId())
                .nombreCompleto(participante.getNombreCompleto())
                .avatarId(participante.getAvatarId())
                .tokenJugador(participante.getTokenJugador())
                .estadoActual(estado)
                .build();
    }

    @Override
    @Transactional
    public QuizEstadoVivoDto iniciarOSiguientePregunta(String pin) {
        QuizSesion sesion = buscarSesionPorPin(pin);
        validarPropiedadCurso(sesion.getCapacitacion());
        cancelarTimer(sesion.getPin());

        List<QuizPregunta> preguntas = preguntaRepository
                .findByCapacitacion_CapacitacionIdAndActivoTrueOrderByOrdenAscQuizPreguntaIdAsc(
                        sesion.getCapacitacion().getCapacitacionId()
                );

        if (preguntas.isEmpty()) {
            throw new IllegalArgumentException("La capacitación no tiene preguntas activas para el Quiz.");
        }

        int siguienteIdx = sesion.getPreguntaActualIdx() + 1;
        if (siguienteIdx >= preguntas.size()) {
            sesion.setEstado(EstadoQuizSesion.PODIO_FINAL);
            sesion.setFechaFin(LocalDateTime.now());
            sesion = sesionRepository.save(sesion);

            QuizEstadoVivoDto estadoPodio = construirEstadoVivo(sesion);
            emitirEstado(sesion.getPin(), estadoPodio);
            return estadoPodio;
        }

        QuizPregunta preguntaActiva = preguntas.get(siguienteIdx);
        int duracion = (preguntaActiva.getTiempoSegundos() != null && preguntaActiva.getTiempoSegundos() >= 5)
                ? preguntaActiva.getTiempoSegundos()
                : 10;

        sesion.setPreguntaActualIdx(siguienteIdx);
        sesion.setEstado(EstadoQuizSesion.PREGUNTA_ACTIVA);
        sesion.setPreguntaInicioMs(System.currentTimeMillis());
        sesion = sesionRepository.save(sesion);

        QuizEstadoVivoDto estado = construirEstadoVivo(sesion);
        emitirEstado(sesion.getPin(), estado);

        programarCierreAutomatico(sesion.getPin(), siguienteIdx, duracion);
        return estado;
    }

    @Override
    @Transactional
    public QuizEstadoVivoDto mostrarResultadoPreguntaActual(String pin) {
        QuizSesion sesion = buscarSesionPorPin(pin);
        validarPropiedadCurso(sesion.getCapacitacion());
        cancelarTimer(sesion.getPin());

        if (sesion.getEstado() == EstadoQuizSesion.PREGUNTA_ACTIVA) {
            sesion.setEstado(EstadoQuizSesion.RESULTADO_PREGUNTA);
            sesion = sesionRepository.save(sesion);
        }

        QuizEstadoVivoDto estado = construirEstadoVivo(sesion);
        emitirEstado(sesion.getPin(), estado);
        return estado;
    }

    @Override
    @Transactional
    public QuizResponderResponse registrarRespuesta(String pin, QuizResponderRequest request) {
        QuizSesion sesion = buscarSesionPorPin(pin);

        if (sesion.getEstado() != EstadoQuizSesion.PREGUNTA_ACTIVA) {
            throw new IllegalArgumentException("El tiempo para responder esta pregunta ya terminó.");
        }

        QuizParticipante participante = participanteRepository.findByTokenJugador(request.getTokenJugador().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Participante no encontrado en la sala."));

        if (!participante.getSesion().getQuizSesionId().equals(sesion.getQuizSesionId())) {
            throw new AccessDeniedException("El jugador no pertenece a esta sesión.");
        }

        List<QuizPregunta> preguntas = preguntaRepository
                .findByCapacitacion_CapacitacionIdAndActivoTrueOrderByOrdenAscQuizPreguntaIdAsc(
                        sesion.getCapacitacion().getCapacitacionId()
                );

        int idx = sesion.getPreguntaActualIdx();
        if (idx < 0 || idx >= preguntas.size()) {
            throw new IllegalArgumentException("No hay una pregunta activa en este momento.");
        }

        QuizPregunta preguntaActual = preguntas.get(idx);
        if (!preguntaActual.getQuizPreguntaId().equals(request.getQuizPreguntaId())) {
            throw new IllegalArgumentException("La pregunta enviada no corresponde a la pregunta activa.");
        }

        boolean yaRespondio = respuestaRepository
                .existsBySesion_QuizSesionIdAndParticipante_QuizParticipanteIdAndPregunta_QuizPreguntaId(
                        sesion.getQuizSesionId(),
                        participante.getQuizParticipanteId(),
                        preguntaActual.getQuizPreguntaId()
                );
        if (yaRespondio) {
            return QuizResponderResponse.builder()
                    .registrada(false)
                    .esCorrecta(false)
                    .puntosObtenidos(0)
                    .puntajeTotal(participante.getPuntajeTotal())
                    .tiempoMs(0L)
                    .mensaje("Ya registraste tu respuesta para esta pregunta.")
                    .build();
        }

        int duracionSeg = (preguntaActual.getTiempoSegundos() != null && preguntaActual.getTiempoSegundos() >= 5)
                ? preguntaActual.getTiempoSegundos()
                : 10;
        long duracionMs = duracionSeg * 1000L;
        long inicioMs = sesion.getPreguntaInicioMs() != null ? sesion.getPreguntaInicioMs() : System.currentTimeMillis();
        long tiempoMs = Math.max(0L, System.currentTimeMillis() - inicioMs);

        if (tiempoMs > duracionMs + TOLERANCIA_RED_MS) {
            throw new IllegalArgumentException("Se agotó el tiempo de respuesta.");
        }

        String opcion = request.getOpcionMarcada().trim().toUpperCase();
        boolean esCorrecta = preguntaActual.getRespuestaCorrecta().equalsIgnoreCase(opcion);
        int puntos = 0;
        if (esCorrecta) {
            double ratioRestante = Math.max(0.0, (duracionMs - Math.min(tiempoMs, duracionMs)) / (double) duracionMs);
            puntos = 500 + (int) Math.round(500.0 * ratioRestante);
        }

        QuizRespuesta respuesta = QuizRespuesta.builder()
                .sesion(sesion)
                .participante(participante)
                .pregunta(preguntaActual)
                .opcionMarcada(opcion)
                .esCorrecta(esCorrecta)
                .tiempoMs(Math.min(tiempoMs, duracionMs))
                .puntosObtenidos(puntos)
                .fechaRespuesta(LocalDateTime.now())
                .build();
        respuestaRepository.save(respuesta);

        if (puntos > 0) {
            participante.setPuntajeTotal(participante.getPuntajeTotal() + puntos);
            participanteRepository.save(participante);
        }

        long totalParticipantes = participanteRepository.countBySesion_QuizSesionId(sesion.getQuizSesionId());
        long totalRespuestas = respuestaRepository.countBySesion_QuizSesionIdAndPregunta_QuizPreguntaId(
                sesion.getQuizSesionId(),
                preguntaActual.getQuizPreguntaId()
        );

        // Si todos los participantes conectados ya respondieron, cerramos la pregunta automáticamente
        if (totalParticipantes > 0 && totalRespuestas >= totalParticipantes) {
            cancelarTimer(sesion.getPin());
            sesion.setEstado(EstadoQuizSesion.RESULTADO_PREGUNTA);
            sesion = sesionRepository.save(sesion);
        }

        emitirEstado(sesion.getPin(), construirEstadoVivo(sesion));

        return QuizResponderResponse.builder()
                .registrada(true)
                .esCorrecta(esCorrecta)
                .puntosObtenidos(puntos)
                .puntajeTotal(participante.getPuntajeTotal())
                .tiempoMs(Math.min(tiempoMs, duracionMs))
                .mensaje(esCorrecta ? "¡Respuesta correcta!" : "Respuesta registrada.")
                .build();
    }

    @Override
    @Transactional
    public QuizEstadoVivoDto finalizarSesion(String pin) {
        QuizSesion sesion = buscarSesionPorPin(pin);
        validarPropiedadCurso(sesion.getCapacitacion());
        cancelarTimer(sesion.getPin());

        sesion.setEstado(EstadoQuizSesion.FINALIZADA);
        if (sesion.getFechaFin() == null) {
            sesion.setFechaFin(LocalDateTime.now());
        }
        sesion = sesionRepository.save(sesion);

        QuizEstadoVivoDto estado = construirEstadoVivo(sesion);
        emitirEstado(sesion.getPin(), estado);
        return estado;
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuizReporteSesionDto> listarSesiones(Long capacitacionId) {
        List<QuizSesion> sesiones = (capacitacionId != null)
                ? sesionRepository.findByCapacitacion_CapacitacionIdOrderByFechaCreacionDesc(capacitacionId)
                : sesionRepository.findAllByOrderByFechaCreacionDesc();

        String rol = currentUserContext.getRol();
        Long miId = currentUserContext.getPerfilId();

        return sesiones.stream()
                .filter(s -> !RolesSistema.CREADOR.equals(rol)
                        || miId == null
                        || (s.getCapacitacion().getCreador() != null && miId.equals(s.getCapacitacion().getCreador().getPerfilId())))
                .map(this::construirReporteResumen)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public QuizReporteSesionDto obtenerReporteSesion(Long sesionId) {
        QuizSesion sesion = sesionRepository.findById(sesionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sesión de Quiz no encontrada con ID: " + sesionId));
        validarPropiedadCurso(sesion.getCapacitacion());
        return construirReporteCompleto(sesion);
    }

    @Override
    @Transactional(readOnly = true)
    public String exportarReporteCsv(Long sesionId) {
        QuizReporteSesionDto reporte = obtenerReporteSesion(sesionId);
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("REPORTE DE SESIÓN QUIZ EN VIVO\n");
        sb.append("Capacitación;").append(limpiarCsv(reporte.getCapacitacionCodigo() + " - " + reporte.getCapacitacionTitulo())).append('\n');
        sb.append("PIN;").append(limpiarCsv(reporte.getPin())).append('\n');
        sb.append("Fecha;").append(reporte.getFechaCreacion() != null ? FMT_FECHA.format(reporte.getFechaCreacion()) : "").append('\n');
        sb.append("Participantes;").append(reporte.getTotalParticipantes()).append('\n');
        sb.append("Acierto Global (%);").append(reporte.getPorcentajeAciertoGlobal()).append('\n');
        sb.append('\n');

        sb.append("RANKING DE PARTICIPANTES\n");
        sb.append("Posición;Nombre Completo;Avatar;Puntaje Total;Aciertos;Respondidas;Tiempo Promedio (s)\n");
        for (QuizReporteSesionDto.RankingParticipanteDetalle r : reporte.getRanking()) {
            double seg = Math.round((r.getTiempoPromedioMs() / 1000.0) * 100.0) / 100.0;
            sb.append(r.getPosicion()).append(';')
                    .append(limpiarCsv(r.getNombreCompleto())).append(';')
                    .append(limpiarCsv(r.getAvatarId())).append(';')
                    .append(r.getPuntajeTotal()).append(';')
                    .append(r.getAciertos()).append(';')
                    .append(r.getTotalRespondidas()).append(';')
                    .append(seg).append('\n');
        }

        sb.append('\n');
        sb.append("ESTADÍSTICAS POR PREGUNTA\n");
        sb.append("N°;Enunciado;Correcta;Total Respuestas;Aciertos;% Acierto;Marcados A;Marcados B;Marcados C;Marcados D\n");
        for (QuizReporteSesionDto.EstadisticaPreguntaDetalle ep : reporte.getEstadisticasPorPregunta()) {
            Map<String, Long> dist = ep.getDistribucion();
            sb.append(ep.getNumero()).append(';')
                    .append(limpiarCsv(ep.getEnunciado())).append(';')
                    .append(limpiarCsv(ep.getRespuestaCorrecta())).append(';')
                    .append(ep.getTotalRespuestas()).append(';')
                    .append(ep.getTotalAciertos()).append(';')
                    .append(ep.getPorcentajeAcierto()).append(';')
                    .append(dist.getOrDefault("A", 0L)).append(';')
                    .append(dist.getOrDefault("B", 0L)).append(';')
                    .append(dist.getOrDefault("C", 0L)).append(';')
                    .append(dist.getOrDefault("D", 0L)).append('\n');
        }

        return sb.toString();
    }

    private void programarCierreAutomatico(String pin, int preguntaIdxEsperado, int duracionSegundos) {
        ScheduledFuture<?> future = scheduler.schedule(() -> {
            try {
                QuizEstadoVivoDto estadoActualizado = transactionTemplate.execute(status -> {
                    Optional<QuizSesion> opt = sesionRepository.findByPin(pin);
                    if (opt.isEmpty()) return null;
                    QuizSesion s = opt.get();
                    if (s.getEstado() == EstadoQuizSesion.PREGUNTA_ACTIVA
                            && Objects.equals(s.getPreguntaActualIdx(), preguntaIdxEsperado)) {
                        s.setEstado(EstadoQuizSesion.RESULTADO_PREGUNTA);
                        s = sesionRepository.save(s);
                        return construirEstadoVivo(s);
                    }
                    return null;
                });
                if (estadoActualizado != null) {
                    emitirEstado(pin, estadoActualizado);
                }
            } catch (Exception ignored) {
            } finally {
                timersActivos.remove(pin);
            }
        }, duracionSegundos, TimeUnit.SECONDS);

        timersActivos.put(pin, future);
    }

    private void cancelarTimer(String pin) {
        ScheduledFuture<?> prev = timersActivos.remove(pin);
        if (prev != null) {
            prev.cancel(false);
        }
    }

    private void emitirEstado(String pin, QuizEstadoVivoDto estado) {
        messagingTemplate.convertAndSend("/topic/quiz/" + pin, estado);
    }

    private QuizSesion buscarSesionPorPin(String pin) {
        return sesionRepository.findByPin(pin.trim())
                .orElseThrow(() -> new ResourceNotFoundException("No existe ninguna sala activa con el PIN: " + pin));
    }

    private String generarPinUnico() {
        for (int i = 0; i < 30; i++) {
            String pin = String.valueOf(100000 + random.nextInt(900000));
            if (!sesionRepository.existsByPin(pin)) {
                return pin;
            }
        }
        return String.valueOf(System.currentTimeMillis() % 1000000L);
    }

    private QuizEstadoVivoDto construirEstadoVivo(QuizSesion sesion) {
        List<QuizPregunta> preguntas = preguntaRepository
                .findByCapacitacion_CapacitacionIdAndActivoTrueOrderByOrdenAscQuizPreguntaIdAsc(
                        sesion.getCapacitacion().getCapacitacionId()
                );

        List<QuizParticipante> participantesDb = participanteRepository
                .findBySesion_QuizSesionIdOrderByPuntajeTotalDescFechaUnionAsc(sesion.getQuizSesionId());

        List<QuizEstadoVivoDto.ParticipanteRankingDto> ranking = new ArrayList<>();
        for (int i = 0; i < participantesDb.size(); i++) {
            QuizParticipante p = participantesDb.get(i);
            ranking.add(QuizEstadoVivoDto.ParticipanteRankingDto.builder()
                    .participanteId(p.getQuizParticipanteId())
                    .nombreCompleto(p.getNombreCompleto())
                    .avatarId(p.getAvatarId())
                    .puntajeTotal(p.getPuntajeTotal())
                    .posicion(i + 1)
                    .build());
        }

        QuizEstadoVivoDto.PreguntaActivaDto preguntaDto = null;
        int duracionSeg = 10;
        int segundosRestantes = 0;
        int totalRespuestasActual = 0;
        Map<String, Long> distribucion = new LinkedHashMap<>();

        int idx = sesion.getPreguntaActualIdx();
        if (idx >= 0 && idx < preguntas.size()
                && (sesion.getEstado() == EstadoQuizSesion.PREGUNTA_ACTIVA
                || sesion.getEstado() == EstadoQuizSesion.RESULTADO_PREGUNTA)) {
            QuizPregunta q = preguntas.get(idx);
            duracionSeg = (q.getTiempoSegundos() != null && q.getTiempoSegundos() >= 5) ? q.getTiempoSegundos() : 10;
            boolean revelarRespuesta = sesion.getEstado() == EstadoQuizSesion.RESULTADO_PREGUNTA;

            if (sesion.getEstado() == EstadoQuizSesion.PREGUNTA_ACTIVA && sesion.getPreguntaInicioMs() != null) {
                long transcurrido = Math.max(0L, System.currentTimeMillis() - sesion.getPreguntaInicioMs());
                segundosRestantes = (int) Math.max(0L, Math.ceil((duracionSeg * 1000L - transcurrido) / 1000.0));
            }

            List<QuizRespuesta> respsPregunta = respuestaRepository
                    .findBySesion_QuizSesionIdAndPregunta_QuizPreguntaId(sesion.getQuizSesionId(), q.getQuizPreguntaId());
            totalRespuestasActual = respsPregunta.size();

            if (revelarRespuesta) {
                distribucion.put("A", 0L);
                distribucion.put("B", 0L);
                if (q.getCantidadOpciones() == 4) {
                    distribucion.put("C", 0L);
                    distribucion.put("D", 0L);
                }
                for (QuizRespuesta r : respsPregunta) {
                    String opt = r.getOpcionMarcada().toUpperCase();
                    distribucion.put(opt, distribucion.getOrDefault(opt, 0L) + 1L);
                }
            }

            preguntaDto = QuizEstadoVivoDto.PreguntaActivaDto.builder()
                    .quizPreguntaId(q.getQuizPreguntaId())
                    .numero(idx + 1)
                    .enunciado(q.getEnunciado())
                    .imagenUrl(q.getImagenUrl())
                    .cantidadOpciones(q.getCantidadOpciones())
                    .opcionA(q.getOpcionA())
                    .opcionB(q.getOpcionB())
                    .opcionC(q.getOpcionC())
                    .opcionD(q.getOpcionD())
                    .tiempoSegundos(duracionSeg)
                    .respuestaCorrecta(revelarRespuesta ? q.getRespuestaCorrecta() : null)
                    .build();
        }

        return QuizEstadoVivoDto.builder()
                .sesionId(sesion.getQuizSesionId())
                .pin(sesion.getPin())
                .capacitacionId(sesion.getCapacitacion().getCapacitacionId())
                .capacitacionCodigo(sesion.getCapacitacion().getCodigo())
                .capacitacionTitulo(sesion.getCapacitacion().getTitulo())
                .estado(sesion.getEstado())
                .preguntaActualIdx(sesion.getPreguntaActualIdx())
                .totalPreguntas(preguntas.size())
                .duracionSegundos(duracionSeg)
                .segundosRestantes(segundosRestantes)
                .preguntaInicioMs(sesion.getPreguntaInicioMs())
                .servidorAhoraMs(System.currentTimeMillis())
                .fechaCreacion(sesion.getFechaCreacion())
                .fechaFin(sesion.getFechaFin())
                .preguntaActual(preguntaDto)
                .totalRespuestasPreguntaActual(totalRespuestasActual)
                .distribucionOpciones(distribucion)
                .participantes(ranking)
                .build();
    }

    private QuizReporteSesionDto construirReporteResumen(QuizSesion sesion) {
        long totalParticipantes = participanteRepository.countBySesion_QuizSesionId(sesion.getQuizSesionId());
        long totalPreguntas = preguntaRepository.countByCapacitacion_CapacitacionIdAndActivoTrue(
                sesion.getCapacitacion().getCapacitacionId()
        );
        List<QuizRespuesta> resps = respuestaRepository.findBySesion_QuizSesionId(sesion.getQuizSesionId());
        long aciertos = resps.stream().filter(r -> Boolean.TRUE.equals(r.getEsCorrecta())).count();
        double pctGlobal = resps.isEmpty() ? 0.0 : Math.round((aciertos * 1000.0) / resps.size()) / 10.0;

        return QuizReporteSesionDto.builder()
                .sesionId(sesion.getQuizSesionId())
                .pin(sesion.getPin())
                .capacitacionId(sesion.getCapacitacion().getCapacitacionId())
                .capacitacionCodigo(sesion.getCapacitacion().getCodigo())
                .capacitacionTitulo(sesion.getCapacitacion().getTitulo())
                .estado(sesion.getEstado())
                .fechaCreacion(sesion.getFechaCreacion())
                .fechaFin(sesion.getFechaFin())
                .totalParticipantes((int) totalParticipantes)
                .totalPreguntas((int) totalPreguntas)
                .porcentajeAciertoGlobal(pctGlobal)
                .ranking(List.of())
                .estadisticasPorPregunta(List.of())
                .build();
    }

    private QuizReporteSesionDto construirReporteCompleto(QuizSesion sesion) {
        List<QuizPregunta> preguntas = preguntaRepository
                .findByCapacitacion_CapacitacionIdAndActivoTrueOrderByOrdenAscQuizPreguntaIdAsc(
                        sesion.getCapacitacion().getCapacitacionId()
                );
        List<QuizParticipante> participantes = participanteRepository
                .findBySesion_QuizSesionIdOrderByPuntajeTotalDescFechaUnionAsc(sesion.getQuizSesionId());
        List<QuizRespuesta> respuestas = respuestaRepository.findBySesion_QuizSesionId(sesion.getQuizSesionId());

        Map<Long, List<QuizRespuesta>> porParticipante = new HashMap<>();
        Map<Long, List<QuizRespuesta>> porPregunta = new HashMap<>();
        for (QuizRespuesta r : respuestas) {
            porParticipante.computeIfAbsent(r.getParticipante().getQuizParticipanteId(), k -> new ArrayList<>()).add(r);
            porPregunta.computeIfAbsent(r.getPregunta().getQuizPreguntaId(), k -> new ArrayList<>()).add(r);
        }

        List<QuizReporteSesionDto.RankingParticipanteDetalle> ranking = new ArrayList<>();
        for (int i = 0; i < participantes.size(); i++) {
            QuizParticipante p = participantes.get(i);
            List<QuizRespuesta> rList = porParticipante.getOrDefault(p.getQuizParticipanteId(), List.of());
            int aciertos = (int) rList.stream().filter(r -> Boolean.TRUE.equals(r.getEsCorrecta())).count();
            long tiempoProm = rList.isEmpty() ? 0L : Math.round(rList.stream().mapToLong(QuizRespuesta::getTiempoMs).average().orElse(0.0));

            ranking.add(QuizReporteSesionDto.RankingParticipanteDetalle.builder()
                    .posicion(i + 1)
                    .participanteId(p.getQuizParticipanteId())
                    .nombreCompleto(p.getNombreCompleto())
                    .avatarId(p.getAvatarId())
                    .puntajeTotal(p.getPuntajeTotal())
                    .aciertos(aciertos)
                    .totalRespondidas(rList.size())
                    .tiempoPromedioMs(tiempoProm)
                    .build());
        }

        List<QuizReporteSesionDto.EstadisticaPreguntaDetalle> statsPreguntas = new ArrayList<>();
        for (int i = 0; i < preguntas.size(); i++) {
            QuizPregunta q = preguntas.get(i);
            List<QuizRespuesta> rList = porPregunta.getOrDefault(q.getQuizPreguntaId(), List.of());
            int aciertos = (int) rList.stream().filter(r -> Boolean.TRUE.equals(r.getEsCorrecta())).count();
            double pct = rList.isEmpty() ? 0.0 : Math.round((aciertos * 1000.0) / rList.size()) / 10.0;

            Map<String, Long> dist = new LinkedHashMap<>();
            dist.put("A", 0L);
            dist.put("B", 0L);
            if (q.getCantidadOpciones() == 4) {
                dist.put("C", 0L);
                dist.put("D", 0L);
            }
            for (QuizRespuesta r : rList) {
                String opt = r.getOpcionMarcada().toUpperCase();
                dist.put(opt, dist.getOrDefault(opt, 0L) + 1L);
            }

            statsPreguntas.add(QuizReporteSesionDto.EstadisticaPreguntaDetalle.builder()
                    .numero(i + 1)
                    .quizPreguntaId(q.getQuizPreguntaId())
                    .enunciado(q.getEnunciado())
                    .respuestaCorrecta(q.getRespuestaCorrecta())
                    .totalRespuestas(rList.size())
                    .totalAciertos(aciertos)
                    .porcentajeAcierto(pct)
                    .distribucion(dist)
                    .build());
        }

        long totalAciertos = respuestas.stream().filter(r -> Boolean.TRUE.equals(r.getEsCorrecta())).count();
        double pctGlobal = respuestas.isEmpty() ? 0.0 : Math.round((totalAciertos * 1000.0) / respuestas.size()) / 10.0;

        return QuizReporteSesionDto.builder()
                .sesionId(sesion.getQuizSesionId())
                .pin(sesion.getPin())
                .capacitacionId(sesion.getCapacitacion().getCapacitacionId())
                .capacitacionCodigo(sesion.getCapacitacion().getCodigo())
                .capacitacionTitulo(sesion.getCapacitacion().getTitulo())
                .estado(sesion.getEstado())
                .fechaCreacion(sesion.getFechaCreacion())
                .fechaFin(sesion.getFechaFin())
                .totalParticipantes(participantes.size())
                .totalPreguntas(preguntas.size())
                .porcentajeAciertoGlobal(pctGlobal)
                .ranking(ranking)
                .estadisticasPorPregunta(statsPreguntas)
                .build();
    }

    private String limpiarCsv(String val) {
        if (val == null) return "";
        return "\"" + val.replace("\"", "\"\"").replace("\n", " ").replace("\r", " ") + "\"";
    }

    private void validarPropiedadCurso(Capacitacion cap) {
        try {
            String rol = currentUserContext.getRol();
            Long miId = currentUserContext.getPerfilId();
            if (RolesSistema.CREADOR.equals(rol) && miId != null) {
                if (cap.getCreador() == null || !miId.equals(cap.getCreador().getPerfilId())) {
                    throw new AccessDeniedException("Solo puede operar sesiones de Quiz de sus propias capacitaciones.");
                }
            }
        } catch (AccessDeniedException ex) {
            throw ex;
        } catch (Exception ignored) {
        }
    }
}
