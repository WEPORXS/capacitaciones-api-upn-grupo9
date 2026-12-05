package com.upn.capacitaciones.api.grupo.service.impl;

import com.upn.capacitaciones.api.capacitacion.entity.Capacitacion;
import com.upn.capacitaciones.api.capacitacion.repository.CapacitacionRepository;
import com.upn.capacitaciones.api.common.exception.ResourceNotFoundException;
import com.upn.capacitaciones.api.common.security.CurrentUserContext;
import com.upn.capacitaciones.api.common.security.RolesSistema;
import com.upn.capacitaciones.api.grupo.dto.GrupoRequest;
import com.upn.capacitaciones.api.grupo.dto.GrupoResponse;
import com.upn.capacitaciones.api.grupo.entity.Grupo;
import com.upn.capacitaciones.api.grupo.repository.GrupoRepository;
import com.upn.capacitaciones.api.grupo.service.GrupoService;
import com.upn.capacitaciones.api.perfil.entity.Perfil;
import com.upn.capacitaciones.api.perfil.repository.PerfilRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class GrupoServiceImpl implements GrupoService {

    private final GrupoRepository grupoRepository;
    private final PerfilRepository perfilRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final CurrentUserContext currentUserContext;

    @Override
    @Transactional(readOnly = true)
    public List<GrupoResponse> listar() {
        String rol = obtenerRolSeguro();
        Long miId = obtenerPerfilIdSeguro();

        if (RolesSistema.CREADOR.equals(rol) && miId != null) {
            return grupoRepository.findByCreador_PerfilIdAndActivoTrueOrderByFechaCreacionDesc(miId)
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }

        return grupoRepository.findByActivoTrueOrderByFechaCreacionDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public GrupoResponse obtenerPorId(Long id) {
        Grupo grupo = grupoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grupo no encontrado con ID: " + id));
        validarPropiedadGrupo(grupo, "consultar");
        return toResponse(grupo);
    }

    @Override
    @Transactional
    public GrupoResponse crear(GrupoRequest request) {
        Long miId = obtenerPerfilIdSeguro();
        Perfil creador = (miId != null)
                ? perfilRepository.findById(miId).orElse(null)
                : null;

        Set<Perfil> alumnos = resolverAlumnosPermitidos(request.getAlumnoIds());

        Grupo grupo = Grupo.builder()
                .nombre(request.getNombre().trim())
                .descripcion(request.getDescripcion() != null ? request.getDescripcion().trim() : "")
                .activo(true)
                .fechaCreacion(LocalDateTime.now())
                .creador(creador)
                .alumnos(alumnos)
                .build();

        return toResponse(grupoRepository.save(grupo));
    }

    @Override
    @Transactional
    public GrupoResponse actualizar(Long id, GrupoRequest request) {
        Grupo grupo = grupoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grupo no encontrado con ID: " + id));

        validarPropiedadGrupo(grupo, "modificar");

        grupo.setNombre(request.getNombre().trim());
        grupo.setDescripcion(request.getDescripcion() != null ? request.getDescripcion().trim() : "");
        if (request.getAlumnoIds() != null) {
            grupo.setAlumnos(resolverAlumnosPermitidos(request.getAlumnoIds()));
        }

        return toResponse(grupoRepository.save(grupo));
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Grupo grupo = grupoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grupo no encontrado con ID: " + id));

        validarPropiedadGrupo(grupo, "eliminar");
        grupo.setActivo(false);
        grupoRepository.save(grupo);
    }

    private Set<Perfil> resolverAlumnosPermitidos(List<Long> alumnoIds) {
        if (alumnoIds == null || alumnoIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        String rol = obtenerRolSeguro();
        Long miId = obtenerPerfilIdSeguro();

        List<Perfil> candidatos = perfilRepository.findAllById(alumnoIds);
        Set<Perfil> resultado = new LinkedHashSet<>();

        for (Perfil p : candidatos) {
            if (!RolesSistema.ALUMNO.equals(p.getRol())) {
                continue;
            }
            if (RolesSistema.CREADOR.equals(rol) && miId != null) {
                boolean esSuAlumno = p.getCreadoPor() != null && miId.equals(p.getCreadoPor().getPerfilId());
                if (!esSuAlumno) {
                    throw new AccessDeniedException("Solo puede agregar a sus propios alumnos dentro del grupo");
                }
            }
            resultado.add(p);
        }
        return resultado;
    }

    private void validarPropiedadGrupo(Grupo grupo, String accion) {
        String rol = obtenerRolSeguro();
        Long miId = obtenerPerfilIdSeguro();
        if (RolesSistema.CREADOR.equals(rol) && miId != null) {
            if (grupo.getCreador() == null || !miId.equals(grupo.getCreador().getPerfilId())) {
                throw new AccessDeniedException("No cuenta con permisos para " + accion + " el grupo de otro instructor");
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

    private GrupoResponse toResponse(Grupo g) {
        List<GrupoResponse.AlumnoGrupoDto> alumnosDto = (g.getAlumnos() == null)
                ? Collections.emptyList()
                : g.getAlumnos().stream()
                .map(a -> GrupoResponse.AlumnoGrupoDto.builder()
                        .perfilId(a.getPerfilId())
                        .nombreCompleto(a.getNombreCompleto())
                        .email(a.getEmail())
                        .activo(a.getActivo())
                        .build())
                .toList();

        List<Capacitacion> cursos = (g.getGrupoId() == null)
                ? Collections.emptyList()
                : capacitacionRepository.findDistinctByGruposAsignados_GrupoIdAndActivoTrue(g.getGrupoId());

        List<GrupoResponse.CapacitacionGrupoDto> cursosDto = cursos.stream()
                .map(c -> GrupoResponse.CapacitacionGrupoDto.builder()
                        .capacitacionId(c.getCapacitacionId())
                        .codigo(c.getCodigo())
                        .titulo(c.getTitulo())
                        .build())
                .toList();

        return GrupoResponse.builder()
                .grupoId(g.getGrupoId())
                .nombre(g.getNombre())
                .descripcion(g.getDescripcion())
                .activo(g.getActivo())
                .fechaCreacion(g.getFechaCreacion())
                .creadorId(g.getCreador() != null ? g.getCreador().getPerfilId() : null)
                .nombreCreador(g.getCreador() != null ? g.getCreador().getNombreCompleto() : "Administración General")
                .emailCreador(g.getCreador() != null ? g.getCreador().getEmail() : null)
                .totalAlumnos(alumnosDto.size())
                .alumnos(alumnosDto)
                .capacitacionesAsignadas(cursosDto)
                .build();
    }
}
