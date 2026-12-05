package com.upn.capacitaciones.api.capacitacion.service.impl;

import com.upn.capacitaciones.api.capacitacion.dto.CapacitacionRequest;
import com.upn.capacitaciones.api.capacitacion.dto.CapacitacionResponse;
import com.upn.capacitaciones.api.capacitacion.entity.Auditoria;
import com.upn.capacitaciones.api.capacitacion.entity.Capacitacion;
import com.upn.capacitaciones.api.capacitacion.repository.AuditoriaRepository;
import com.upn.capacitaciones.api.capacitacion.repository.CapacitacionRepository;
import com.upn.capacitaciones.api.capacitacion.service.CapacitacionService;
import com.upn.capacitaciones.api.common.exception.DuplicateResourceException;
import com.upn.capacitaciones.api.common.exception.ResourceNotFoundException;
import com.upn.capacitaciones.api.common.security.CurrentUserContext;
import com.upn.capacitaciones.api.common.security.RolesSistema;
import com.upn.capacitaciones.api.grupo.entity.Grupo;
import com.upn.capacitaciones.api.grupo.repository.GrupoRepository;
import com.upn.capacitaciones.api.perfil.entity.Perfil;
import com.upn.capacitaciones.api.perfil.repository.PerfilRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CapacitacionServiceImpl implements CapacitacionService {

    private static final Set<String> CAMPOS_SORT_PERMITIDOS = Set.of(
            "codigo", "titulo", "nivel", "notaMinima", "capacitacionId"
    );

    private final CapacitacionRepository capacitacionRepository;
    private final AuditoriaRepository auditoriaRepository;
    private final PerfilRepository perfilRepository;
    private final GrupoRepository grupoRepository;
    private final CurrentUserContext currentUserContext;

    @Override
    @Transactional(readOnly = true)
    public List<CapacitacionResponse> listar() {
        String rol = obtenerRolSeguro();
        Long miId = obtenerPerfilIdSeguro();

        if (RolesSistema.CREADOR.equals(rol) && miId != null) {
            return capacitacionRepository.findByCreador_PerfilIdAndActivoTrue(miId).stream()
                    .map(this::toResponse)
                    .toList();
        }

        if (RolesSistema.ALUMNO.equals(rol) && miId != null) {
            return listarPaginado(0, 100, "", "TODOS", "codigo").getContent();
        }

        return capacitacionRepository.findAll().stream()
                .filter(c -> Boolean.TRUE.equals(c.getActivo()))
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CapacitacionResponse> listarPaginado(int page, int size, String texto, String nivel, String sortBy) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Paginación fuera de rango: page debe ser >= 0 y size entre 1 y 100");
        }

        String campoOrden = (sortBy != null && CAMPOS_SORT_PERMITIDOS.contains(sortBy)) ? sortBy : "codigo";
        Sort ordenDeterminista = Sort.by(campoOrden).ascending()
                .and(Sort.by("capacitacionId").ascending());

        Pageable pageable = PageRequest.of(page, size, ordenDeterminista);

        String textoLimpio = (texto != null && texto.length() > 100)
                ? texto.substring(0, 100).trim()
                : (texto != null ? texto.trim() : "");
        String nivelLimpio = (nivel != null) ? nivel.trim().toUpperCase() : "TODOS";

        String rol = obtenerRolSeguro();
        Long miId = obtenerPerfilIdSeguro();
        String miEmail = obtenerEmailSeguro();

        Long creadorFiltro = RolesSistema.CREADOR.equals(rol) ? miId : null;
        boolean esAlumno = RolesSistema.ALUMNO.equals(rol);
        Long instructorAlumnoId = null;

        if (esAlumno && miId != null) {
            Perfil alumno = perfilRepository.findById(miId).orElse(null);
            if (alumno != null && alumno.getCreadoPor() != null
                    && RolesSistema.CREADOR.equals(alumno.getCreadoPor().getRol())) {
                instructorAlumnoId = alumno.getCreadoPor().getPerfilId();
            }
        }

        return capacitacionRepository.buscarActivas(
                        textoLimpio,
                        nivelLimpio,
                        creadorFiltro,
                        esAlumno,
                        miId != null ? miId : -1L,
                        miEmail != null ? miEmail.toLowerCase() : "",
                        instructorAlumnoId,
                        pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public CapacitacionResponse obtenerPorId(Long id) {
        Capacitacion cap = capacitacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Capacitación no encontrada con ID: " + id));
        validarAccesoCreador(cap, "consultar");
        return toResponse(cap);
    }

    @Override
    @Transactional
    public CapacitacionResponse crear(CapacitacionRequest request) {
        String codigoLimpio = request.getCodigo().trim().toUpperCase();
        if (capacitacionRepository.existsByCodigoIgnoreCaseAndActivoTrue(codigoLimpio)) {
            throw new DuplicateResourceException("Ya existe una capacitación activa con el código: " + codigoLimpio);
        }

        Long perfilId = obtenerPerfilIdSeguro();
        String emailUsuario = obtenerEmailSeguro();
        if (emailUsuario == null) {
            emailUsuario = "sistema@upn.edu.pe";
        }

        Perfil creador = (perfilId != null ? perfilRepository.findById(perfilId) : Optional.<Perfil>empty())
                .or(() -> perfilRepository.findAll().stream().findFirst())
                .orElse(null);

        String promptFinal = (request.getTemaPrompt() != null && !request.getTemaPrompt().isBlank())
                ? request.getTemaPrompt()
                : "Formación práctica sobre " + request.getTitulo() + ".";

        Set<Grupo> grupos = resolverGruposSolicitados(request.getGrupoIds());

        Capacitacion entidad = Capacitacion.builder()
                .codigo(codigoLimpio.length() > 10 ? codigoLimpio.substring(0, 10) : codigoLimpio)
                .titulo(request.getTitulo().trim())
                .temaPrompt(promptFinal)
                .nivel(request.getNivel() != null && !request.getNivel().isBlank() ? request.getNivel() : "BASICO")
                .contenidoResumen(request.getContenidoResumen())
                .estado(request.getEstado() != null ? request.getEstado() : "PUBLICADO")
                .notaMinima(request.getNotaMinima() != null ? request.getNotaMinima() : 14.0)
                .activo(request.getActivo() != null ? request.getActivo() : true)
                .creador(creador)
                .gruposAsignados(grupos)
                .build();

        Capacitacion guardada = capacitacionRepository.save(entidad);

        Auditoria auditoria = Auditoria.builder()
                .accion("CREAR_CAPACITACION")
                .entidad("Capacitacion")
                .referenciaId(guardada.getCapacitacionId())
                .detalle("Registro transaccional del curso " + guardada.getCodigo() + " - " + guardada.getTitulo())
                .usuarioEmail(emailUsuario)
                .fechaRegistro(LocalDateTime.now())
                .build();
        auditoriaRepository.save(auditoria);

        return toResponse(guardada);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Auditoria> listarAuditorias() {
        String rol = obtenerRolSeguro();
        String email = obtenerEmailSeguro();
        List<Auditoria> todas = auditoriaRepository.findAllByOrderByFechaRegistroDesc();
        if (RolesSistema.CREADOR.equals(rol) && email != null) {
            return todas.stream()
                    .filter(a -> email.equalsIgnoreCase(a.getUsuarioEmail()))
                    .toList();
        }
        return todas;
    }

    @Override
    @Transactional
    public CapacitacionResponse actualizar(Long id, CapacitacionRequest request) {
        Capacitacion cap = capacitacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Capacitación no encontrada con ID: " + id));

        validarAccesoCreador(cap, "modificar");

        cap.setCodigo(request.getCodigo().trim().toUpperCase());
        cap.setTitulo(request.getTitulo().trim());
        if (request.getTemaPrompt() != null && !request.getTemaPrompt().isBlank()) {
            cap.setTemaPrompt(request.getTemaPrompt());
        }
        if (request.getNivel() != null && !request.getNivel().isBlank()) {
            cap.setNivel(request.getNivel());
        }
        if (request.getContenidoResumen() != null) {
            cap.setContenidoResumen(request.getContenidoResumen());
        }
        if (request.getEstado() != null) {
            cap.setEstado(request.getEstado());
        }
        if (request.getNotaMinima() != null) {
            cap.setNotaMinima(request.getNotaMinima());
        }
        if (request.getActivo() != null) {
            cap.setActivo(request.getActivo());
        }
        if (request.getGrupoIds() != null) {
            cap.setGruposAsignados(resolverGruposSolicitados(request.getGrupoIds()));
        }

        Capacitacion actualizada = capacitacionRepository.save(cap);

        String emailUsuario = obtenerEmailSeguro();
        if (emailUsuario == null) {
            emailUsuario = "sistema@upn.edu.pe";
        }

        auditoriaRepository.save(Auditoria.builder()
                .accion("ACTUALIZAR_CAPACITACION")
                .entidad("Capacitacion")
                .referenciaId(actualizada.getCapacitacionId())
                .detalle("Actualización del curso " + actualizada.getCodigo())
                .usuarioEmail(emailUsuario)
                .fechaRegistro(LocalDateTime.now())
                .build());

        return toResponse(actualizada);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Capacitacion cap = capacitacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Capacitación no encontrada con ID: " + id));

        validarAccesoCreador(cap, "eliminar");

        cap.setActivo(false);
        capacitacionRepository.save(cap);

        String emailUsuario = obtenerEmailSeguro();
        if (emailUsuario == null) {
            emailUsuario = "sistema@upn.edu.pe";
        }

        auditoriaRepository.save(Auditoria.builder()
                .accion("BAJA_LOGICA_CAPACITACION")
                .entidad("Capacitacion")
                .referenciaId(cap.getCapacitacionId())
                .detalle("Baja lógica (activo=false) del curso " + cap.getCodigo())
                .usuarioEmail(emailUsuario)
                .fechaRegistro(LocalDateTime.now())
                .build());
    }

    private Set<Grupo> resolverGruposSolicitados(List<Long> grupoIds) {
        if (grupoIds == null || grupoIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        String rol = obtenerRolSeguro();
        Long miId = obtenerPerfilIdSeguro();

        List<Grupo> encontrados = grupoRepository.findAllByGrupoIdInAndActivoTrue(grupoIds);
        if (RolesSistema.CREADOR.equals(rol) && miId != null) {
            for (Grupo g : encontrados) {
                if (g.getCreador() == null || !miId.equals(g.getCreador().getPerfilId())) {
                    throw new AccessDeniedException("Solo puede asignar grupos creados por usted");
                }
            }
        }
        return new LinkedHashSet<>(encontrados);
    }

    private void validarAccesoCreador(Capacitacion cap, String accion) {
        String rol = obtenerRolSeguro();
        Long miId = obtenerPerfilIdSeguro();
        if (RolesSistema.CREADOR.equals(rol) && miId != null) {
            if (cap.getCreador() == null || !miId.equals(cap.getCreador().getPerfilId())) {
                throw new AccessDeniedException("No tiene permisos para " + accion + " una capacitación de otro creador");
            }
        }
    }

    private String obtenerRolSeguro() {
        try {
            return currentUserContext.getRol();
        } catch (Exception e) {
            return null;
        }
    }

    private Long obtenerPerfilIdSeguro() {
        try {
            return currentUserContext.getPerfilId();
        } catch (Exception e) {
            return null;
        }
    }

    private String obtenerEmailSeguro() {
        try {
            return currentUserContext.getEmail();
        } catch (Exception e) {
            return null;
        }
    }

    private CapacitacionResponse toResponse(Capacitacion c) {
        List<Grupo> gruposActivos = (c.getGruposAsignados() == null)
                ? Collections.emptyList()
                : c.getGruposAsignados().stream()
                .filter(g -> Boolean.TRUE.equals(g.getActivo()))
                .toList();

        return CapacitacionResponse.builder()
                .capacitacionId(c.getCapacitacionId())
                .codigo(c.getCodigo())
                .titulo(c.getTitulo())
                .temaPrompt(c.getTemaPrompt())
                .nivel(c.getNivel())
                .contenidoResumen(c.getContenidoResumen())
                .estado(c.getEstado())
                .notaMinima(c.getNotaMinima())
                .activo(c.getActivo())
                .creadorId(c.getCreador() != null ? c.getCreador().getPerfilId() : null)
                .nombreCreador(c.getCreador() != null ? c.getCreador().getNombreCompleto() : "Sistema SHOHÍN")
                .grupoIds(gruposActivos.stream().map(Grupo::getGrupoId).toList())
                .nombresGrupos(gruposActivos.stream().map(Grupo::getNombre).toList())
                .build();
    }
}
