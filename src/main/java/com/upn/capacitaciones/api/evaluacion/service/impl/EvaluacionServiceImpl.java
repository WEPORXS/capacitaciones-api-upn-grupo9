package com.upn.capacitaciones.api.evaluacion.service.impl;

import com.upn.capacitaciones.api.capacitacion.entity.Capacitacion;
import com.upn.capacitaciones.api.capacitacion.repository.CapacitacionRepository;
import com.upn.capacitaciones.api.common.exception.DuplicateResourceException;
import com.upn.capacitaciones.api.common.exception.ResourceNotFoundException;
import com.upn.capacitaciones.api.common.security.CurrentUserContext;
import com.upn.capacitaciones.api.common.security.RolesSistema;
import com.upn.capacitaciones.api.evaluacion.dto.EvaluacionRequest;
import com.upn.capacitaciones.api.evaluacion.dto.EvaluacionResponse;
import com.upn.capacitaciones.api.evaluacion.dto.ReporteCapacitacionResponse;
import com.upn.capacitaciones.api.evaluacion.entity.Evaluacion;
import com.upn.capacitaciones.api.evaluacion.repository.EvaluacionRepository;
import com.upn.capacitaciones.api.evaluacion.service.EvaluacionService;
import com.upn.capacitaciones.api.grupo.entity.Grupo;
import com.upn.capacitaciones.api.perfil.entity.Perfil;
import com.upn.capacitaciones.api.perfil.repository.PerfilRepository;
import com.upn.capacitaciones.api.pregunta.entity.Pregunta;
import com.upn.capacitaciones.api.pregunta.repository.PreguntaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class EvaluacionServiceImpl implements EvaluacionService {

    private static final DateTimeFormatter FECHA_CSV_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final EvaluacionRepository evaluacionRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final PreguntaRepository preguntaRepository;
    private final PerfilRepository perfilRepository;
    private final CurrentUserContext currentUserContext;

    @Override
    @Transactional
    public EvaluacionResponse rendirEvaluacion(EvaluacionRequest request) {
        Capacitacion capacitacion = capacitacionRepository.findById(request.getCapacitacionId())
                .orElseThrow(() -> new ResourceNotFoundException("Capacitación no encontrada con ID: " + request.getCapacitacionId()));

        Perfil alumno = perfilRepository.findById(currentUserContext.getPerfilId())
                .orElseThrow(() -> new ResourceNotFoundException("Perfil de alumno no encontrado"));

        // Regla de negocio: El alumno NO puede repetir el examen (1 solo intento por capacitación)
        if (evaluacionRepository.existsByAlumno_PerfilIdAndCapacitacion_CapacitacionId(
                alumno.getPerfilId(), capacitacion.getCapacitacionId())) {
            throw new DuplicateResourceException("Usted ya rindió la evaluación de esta capacitación. Solo se permite un (1) intento.");
        }

        List<Pregunta> preguntas = preguntaRepository.findByCapacitacion_CapacitacionIdAndModuloIsNullAndActivoTrue(capacitacion.getCapacitacionId());
        if (preguntas.isEmpty()) {
            throw new ResourceNotFoundException("El Examen Final de esta capacitación aún no tiene preguntas activas registradas");
        }

        int aciertos = 0;
        for (Pregunta p : preguntas) {
            String respuestaMarcada = request.getRespuestas().get(p.getPreguntaId());
            if (respuestaMarcada != null && p.getRespuestaCorrecta().equalsIgnoreCase(respuestaMarcada.trim())) {
                aciertos++;
            }
        }

        double puntaje = Math.round(((aciertos * 20.0) / preguntas.size()) * 100.0) / 100.0;
        double notaMinima = capacitacion.getNotaMinima() != null ? capacitacion.getNotaMinima() : 11.0;
        boolean aprobado = puntaje >= notaMinima;

        Evaluacion evaluacion = Evaluacion.builder()
                .capacitacion(capacitacion)
                .alumno(alumno)
                .puntaje(puntaje)
                .aprobado(aprobado)
                .fechaEvaluacion(LocalDateTime.now())
                .build();

        Evaluacion guardada = evaluacionRepository.save(evaluacion);
        return toResponse(guardada, preguntas.size(), aciertos);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EvaluacionResponse> listarEvaluaciones() {
        String rolActual = currentUserContext.getRol();
        Long perfilActualId = currentUserContext.getPerfilId();

        if (RolesSistema.ALUMNO.equals(rolActual)) {
            return evaluacionRepository.findByAlumno_PerfilIdOrderByFechaEvaluacionDesc(perfilActualId)
                    .stream()
                    .map(e -> toResponse(e, null, null))
                    .toList();
        }

        if (RolesSistema.CREADOR.equals(rolActual)) {
            return evaluacionRepository.findByCapacitacion_Creador_PerfilIdOrderByFechaEvaluacionDesc(perfilActualId)
                    .stream()
                    .map(e -> toResponse(e, null, null))
                    .toList();
        }

        return evaluacionRepository.findAll()
                .stream()
                .map(e -> toResponse(e, null, null))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EvaluacionResponse> listarPorCapacitacion(Long capacitacionId) {
        return evaluacionRepository.findByCapacitacion_CapacitacionIdOrderByFechaEvaluacionDesc(capacitacionId)
                .stream()
                .map(e -> toResponse(e, null, null))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReporteCapacitacionResponse> obtenerReportePorCursos() {
        String rolActual = currentUserContext.getRol();
        Long perfilActualId = currentUserContext.getPerfilId();

        List<Capacitacion> cursos;
        if (RolesSistema.CREADOR.equals(rolActual) && perfilActualId != null) {
            cursos = capacitacionRepository.findByCreador_PerfilIdAndActivoTrue(perfilActualId);
        } else {
            cursos = capacitacionRepository.findAll().stream()
                    .filter(c -> Boolean.TRUE.equals(c.getActivo()))
                    .sorted(Comparator.comparing(Capacitacion::getCodigo, String.CASE_INSENSITIVE_ORDER))
                    .toList();
        }

        List<Perfil> todosAlumnosActivos = perfilRepository.findByRolAndActivoTrue(RolesSistema.ALUMNO);

        return cursos.stream()
                .map(curso -> construirReporteCurso(curso, todosAlumnosActivos))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public String generarReporteCsv(Long capacitacionId) {
        List<ReporteCapacitacionResponse> reportes;

        if (capacitacionId != null) {
            Capacitacion cap = capacitacionRepository.findById(capacitacionId)
                    .orElseThrow(() -> new ResourceNotFoundException("Capacitación no encontrada con ID: " + capacitacionId));

            String rol = currentUserContext.getRol();
            Long miId = currentUserContext.getPerfilId();
            if (RolesSistema.CREADOR.equals(rol) && (cap.getCreador() == null || !miId.equals(cap.getCreador().getPerfilId()))) {
                throw new AccessDeniedException("No tiene permisos para descargar el reporte de una capacitación de otro creador");
            }

            List<Perfil> todosAlumnosActivos = perfilRepository.findByRolAndActivoTrue(RolesSistema.ALUMNO);
            reportes = List.of(construirReporteCurso(cap, todosAlumnosActivos));
        } else {
            reportes = obtenerReportePorCursos();
        }

        // BOM UTF-8 para que Microsoft Excel abra tildes y ñ correctamente al instante
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Codigo Curso;Capacitacion;Nivel;Instructor;Destinatarios;Nota Minima;Alumno;Correo;Estado;Puntaje (0-20);Fecha Evaluacion\r\n");

        for (ReporteCapacitacionResponse rep : reportes) {
            if (rep.getAlumnos().isEmpty()) {
                sb.append(csv(rep.getCodigo())).append(';')
                        .append(csv(rep.getTitulo())).append(';')
                        .append(csv(rep.getNivel())).append(';')
                        .append(csv(rep.getNombreCreador())).append(';')
                        .append(csv(rep.getDestinatarioResumen())).append(';')
                        .append(rep.getNotaMinima() != null ? rep.getNotaMinima() : 14.0).append(';')
                        .append("Sin alumnos asignados;-;PENDIENTE;-;-\r\n");
            } else {
                for (ReporteCapacitacionResponse.DetalleAlumnoReporteDto al : rep.getAlumnos()) {
                    sb.append(csv(rep.getCodigo())).append(';')
                            .append(csv(rep.getTitulo())).append(';')
                            .append(csv(rep.getNivel())).append(';')
                            .append(csv(rep.getNombreCreador())).append(';')
                            .append(csv(rep.getDestinatarioResumen())).append(';')
                            .append(rep.getNotaMinima() != null ? rep.getNotaMinima() : 14.0).append(';')
                            .append(csv(al.getNombreAlumno())).append(';')
                            .append(csv(al.getEmailAlumno())).append(';')
                            .append(csv(al.getEstado())).append(';')
                            .append(al.getPuntaje() != null ? al.getPuntaje() : "-").append(';')
                            .append(al.getFechaEvaluacion() != null ? FECHA_CSV_FMT.format(al.getFechaEvaluacion()) : "Pendiente")
                            .append("\r\n");
                }
            }
        }
        return sb.toString();
    }

    private ReporteCapacitacionResponse construirReporteCurso(Capacitacion curso, List<Perfil> todosAlumnosActivos) {
        List<Evaluacion> evaluacionesCurso = evaluacionRepository
                .findByCapacitacion_CapacitacionIdOrderByFechaEvaluacionDesc(curso.getCapacitacionId());

        // Agrupamos por alumno (si existieran múltiples registros antiguos, conservamos la mejor nota y contamos intentos)
        Map<Long, List<Evaluacion>> evalsPorAlumno = new LinkedHashMap<>();
        for (Evaluacion ev : evaluacionesCurso) {
            if (ev.getAlumno() != null && ev.getAlumno().getPerfilId() != null) {
                evalsPorAlumno.computeIfAbsent(ev.getAlumno().getPerfilId(), k -> new ArrayList<>()).add(ev);
            }
        }

        // 1. Determinar alumnos asignados al curso (Grupos > Individual > Cartera del Creador / Todos)
        Map<Long, Perfil> alumnosDelCurso = new LinkedHashMap<>();
        List<Grupo> gruposActivos = (curso.getGruposAsignados() == null)
                ? Collections.emptyList()
                : curso.getGruposAsignados().stream().filter(g -> Boolean.TRUE.equals(g.getActivo())).toList();

        String destinatarioResumen;
        if (!gruposActivos.isEmpty()) {
            destinatarioResumen = "Grupos: " + String.join(", ", gruposActivos.stream().map(Grupo::getNombre).toList());
            for (Grupo g : gruposActivos) {
                if (g.getAlumnos() != null) {
                    for (Perfil al : g.getAlumnos()) {
                        if (Boolean.TRUE.equals(al.getActivo()) && RolesSistema.ALUMNO.equals(al.getRol())) {
                            alumnosDelCurso.put(al.getPerfilId(), al);
                        }
                    }
                }
            }
        } else {
            String tagDest = extraerDestinatario(curso.getContenidoResumen());
            if (!"TODOS".equalsIgnoreCase(tagDest)) {
                destinatarioResumen = tagDest;
                perfilRepository.findByEmailIgnoreCase(tagDest).ifPresent(al -> alumnosDelCurso.put(al.getPerfilId(), al));
            } else {
                Perfil creador = curso.getCreador();
                if (creador != null && RolesSistema.CREADOR.equals(creador.getRol())) {
                    destinatarioResumen = "Alumnos de " + creador.getNombreCompleto();
                    perfilRepository.findByCreadoPor_PerfilIdAndRolAndActivoTrue(creador.getPerfilId(), RolesSistema.ALUMNO)
                            .forEach(al -> alumnosDelCurso.put(al.getPerfilId(), al));
                } else {
                    destinatarioResumen = "Todo el personal";
                    todosAlumnosActivos.forEach(al -> alumnosDelCurso.put(al.getPerfilId(), al));
                }
            }
        }

        // Asegurar que cualquier alumno que ya rindió examen aparezca aunque luego haya cambiado de grupo
        for (Evaluacion ev : evaluacionesCurso) {
            if (ev.getAlumno() != null && ev.getAlumno().getPerfilId() != null) {
                alumnosDelCurso.putIfAbsent(ev.getAlumno().getPerfilId(), ev.getAlumno());
            }
        }

        List<ReporteCapacitacionResponse.DetalleAlumnoReporteDto> detalles = new ArrayList<>();
        int evaluados = 0;
        int aprobados = 0;
        int desaprobados = 0;
        double sumaNotas = 0.0;
        Double notaMax = null;
        Double notaMin = null;

        for (Perfil al : alumnosDelCurso.values()) {
            List<Evaluacion> intentosAl = evalsPorAlumno.get(al.getPerfilId());
            if (intentosAl != null && !intentosAl.isEmpty()) {
                // Elegimos el intento con mayor puntaje (o el más reciente en caso de empate)
                Evaluacion mejor = intentosAl.stream()
                        .max(Comparator.comparing(Evaluacion::getPuntaje)
                                .thenComparing(ev -> ev.getFechaEvaluacion() != null ? ev.getFechaEvaluacion() : LocalDateTime.MIN))
                        .orElse(intentosAl.get(0));

                evaluados++;
                double nota = mejor.getPuntaje() != null ? mejor.getPuntaje() : 0.0;
                sumaNotas += nota;
                notaMax = (notaMax == null || nota > notaMax) ? nota : notaMax;
                notaMin = (notaMin == null || nota < notaMin) ? nota : notaMin;

                boolean paso = Boolean.TRUE.equals(mejor.getAprobado());
                if (paso) aprobados++;
                else desaprobados++;

                detalles.add(ReporteCapacitacionResponse.DetalleAlumnoReporteDto.builder()
                        .alumnoId(al.getPerfilId())
                        .nombreAlumno(al.getNombreCompleto())
                        .emailAlumno(al.getEmail())
                        .estado(paso ? "APROBADO" : "DESAPROBADO")
                        .puntaje(nota)
                        .fechaEvaluacion(mejor.getFechaEvaluacion())
                        .intentosRegistrados(intentosAl.size())
                        .build());
            } else {
                detalles.add(ReporteCapacitacionResponse.DetalleAlumnoReporteDto.builder()
                        .alumnoId(al.getPerfilId())
                        .nombreAlumno(al.getNombreCompleto())
                        .emailAlumno(al.getEmail())
                        .estado("PENDIENTE")
                        .puntaje(null)
                        .fechaEvaluacion(null)
                        .intentosRegistrados(0)
                        .build());
            }
        }

        // Ordenar: evaluados por puntaje descendente, y luego pendientes alfabéticamente
        detalles.sort((a, b) -> {
            boolean aPend = "PENDIENTE".equals(a.getEstado());
            boolean bPend = "PENDIENTE".equals(b.getEstado());
            if (aPend != bPend) return aPend ? 1 : -1;
            if (!aPend) {
                int cmpNota = Double.compare(b.getPuntaje() != null ? b.getPuntaje() : 0, a.getPuntaje() != null ? a.getPuntaje() : 0);
                if (cmpNota != 0) return cmpNota;
            }
            return a.getNombreAlumno().compareToIgnoreCase(b.getNombreAlumno());
        });

        int totalAsignados = detalles.size();
        int pendientes = Math.max(0, totalAsignados - evaluados);
        double promedio = evaluados > 0 ? Math.round((sumaNotas / evaluados) * 10.0) / 10.0 : 0.0;
        double tasa = evaluados > 0 ? Math.round(((aprobados * 100.0) / evaluados) * 10.0) / 10.0 : 0.0;

        return ReporteCapacitacionResponse.builder()
                .capacitacionId(curso.getCapacitacionId())
                .codigo(curso.getCodigo())
                .titulo(curso.getTitulo())
                .nivel(curso.getNivel())
                .notaMinima(curso.getNotaMinima() != null ? curso.getNotaMinima() : 14.0)
                .creadorId(curso.getCreador() != null ? curso.getCreador().getPerfilId() : null)
                .nombreCreador(curso.getCreador() != null ? curso.getCreador().getNombreCompleto() : "Sistema SHOHÍN")
                .destinatarioResumen(destinatarioResumen)
                .totalAsignados(totalAsignados)
                .totalEvaluados(evaluados)
                .totalPendientes(pendientes)
                .totalAprobados(aprobados)
                .totalDesaprobados(desaprobados)
                .promedioNotas(promedio)
                .notaMaxima(notaMax)
                .notaMinimaObtenida(notaMin)
                .tasaAprobacion(tasa)
                .alumnos(detalles)
                .build();
    }

    private String csv(String valor) {
        if (valor == null) return "";
        String limpio = valor.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ");
        if (limpio.contains(";") || limpio.contains(",") || limpio.contains("\"")) {
            return "\"" + limpio + "\"";
        }
        return limpio;
    }

    private String extraerDestinatario(String contenidoResumen) {
        if (contenidoResumen == null) return "TODOS";
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\[ASIGNADO:([^\\]]+)\\]").matcher(contenidoResumen);
        if (m.find()) {
            return m.group(1);
        }
        return "TODOS";
    }

    private EvaluacionResponse toResponse(Evaluacion e, Integer totalPreguntas, Integer aciertos) {
        Capacitacion cap = e.getCapacitacion();
        Perfil creador = cap != null ? cap.getCreador() : null;
        return EvaluacionResponse.builder()
                .evaluacionId(e.getEvaluacionId())
                .capacitacionId(cap != null ? cap.getCapacitacionId() : null)
                .codigoCapacitacion(cap != null ? cap.getCodigo() : null)
                .tituloCapacitacion(cap != null ? cap.getTitulo() : null)
                .creadorId(creador != null ? creador.getPerfilId() : null)
                .nombreCreador(creador != null ? creador.getNombreCompleto() : "Sistema SHOHÍN")
                .destinatarioAsignado(cap != null ? extraerDestinatario(cap.getContenidoResumen()) : "TODOS")
                .alumnoId(e.getAlumno().getPerfilId())
                .nombreAlumno(e.getAlumno().getNombreCompleto())
                .emailAlumno(e.getAlumno().getEmail())
                .totalPreguntas(totalPreguntas)
                .aciertos(aciertos)
                .puntaje(e.getPuntaje())
                .notaMinimaRequerida(cap != null ? cap.getNotaMinima() : 14.0)
                .aprobado(e.getAprobado())
                .fechaEvaluacion(e.getFechaEvaluacion())
                .build();
    }
}
