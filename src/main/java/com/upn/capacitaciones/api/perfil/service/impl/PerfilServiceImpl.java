package com.upn.capacitaciones.api.perfil.service.impl;

import com.upn.capacitaciones.api.common.exception.DuplicateResourceException;
import com.upn.capacitaciones.api.common.exception.ResourceNotFoundException;
import com.upn.capacitaciones.api.common.security.CurrentUserContext;
import com.upn.capacitaciones.api.common.security.PasswordPolicy;
import com.upn.capacitaciones.api.common.security.RolesSistema;
import com.upn.capacitaciones.api.grupo.entity.Grupo;
import com.upn.capacitaciones.api.grupo.repository.GrupoRepository;
import com.upn.capacitaciones.api.perfil.dto.CambioPasswordRequest;
import com.upn.capacitaciones.api.perfil.dto.PerfilRequest;
import com.upn.capacitaciones.api.perfil.dto.PerfilResponse;
import com.upn.capacitaciones.api.perfil.entity.Perfil;
import com.upn.capacitaciones.api.perfil.repository.PerfilRepository;
import com.upn.capacitaciones.api.perfil.service.PerfilService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PerfilServiceImpl implements PerfilService {

    private final PerfilRepository perfilRepository;
    private final GrupoRepository grupoRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final CurrentUserContext currentUserContext;

    @Override
    @Transactional(readOnly = true)
    public List<PerfilResponse> listar() {
        String rolActual = obtenerRolActualSeguro();
        Long perfilActualId = obtenerPerfilIdSeguro();

        if (RolesSistema.CREADOR.equals(rolActual) && perfilActualId != null) {
            return perfilRepository.findByCreadoPor_PerfilId(perfilActualId).stream()
                    .map(this::toResponse)
                    .toList();
        }

        return perfilRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PerfilResponse obtenerPorId(Long id) {
        Perfil perfil = perfilRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado con ID: " + id));
        validarPropiedadCreador(perfil);
        return toResponse(perfil);
    }

    @Override
    @Transactional
    public PerfilResponse crear(PerfilRequest request) {
        if (perfilRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new DuplicateResourceException("Ya existe un usuario registrado con el correo: " + request.getEmail());
        }

        String rolActual = obtenerRolActualSeguro();
        Long perfilActualId = obtenerPerfilIdSeguro();
        String rolSolicitado = request.getRol().trim().toUpperCase();

        if (RolesSistema.CREADOR.equals(rolActual) && !RolesSistema.ALUMNO.equals(rolSolicitado)) {
            throw new AccessDeniedException("El rol CREADOR únicamente puede registrar cuentas de tipo ALUMNO");
        }

        passwordPolicy.validar(request.getPassword());

        Perfil creador = (perfilActualId != null)
                ? perfilRepository.findById(perfilActualId).orElse(null)
                : null;

        Perfil perfil = Perfil.builder()
                .nombreCompleto(request.getNombreCompleto().trim())
                .email(request.getEmail().trim().toLowerCase())
                .password(passwordEncoder.encode(request.getPassword()))
                .rol(rolSolicitado)
                .activo(request.getActivo() != null ? request.getActivo() : true)
                .creadoPor(creador)
                .build();

        return toResponse(perfilRepository.save(perfil));
    }

    @Override
    @Transactional
    public PerfilResponse actualizar(Long id, PerfilRequest request) {
        Perfil perfil = perfilRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado con ID: " + id));

        passwordPolicy.validar(request.getPassword());

        perfil.setNombreCompleto(request.getNombreCompleto().trim());
        perfil.setEmail(request.getEmail().trim().toLowerCase());
        perfil.setPassword(passwordEncoder.encode(request.getPassword()));
        perfil.setRol(request.getRol().trim().toUpperCase());
        if (request.getActivo() != null) {
            perfil.setActivo(request.getActivo());
        }

        return toResponse(perfilRepository.save(perfil));
    }

    @Override
    @Transactional
    public PerfilResponse cambiarEstado(Long id, boolean activo) {
        Perfil perfil = perfilRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado con ID: " + id));

        Long miId = obtenerPerfilIdSeguro();
        if (!activo && miId != null && miId.equals(id)) {
            throw new IllegalArgumentException("No puede dar de baja su propia sesión activa");
        }

        validarPropiedadCreador(perfil);

        perfil.setActivo(activo);
        return toResponse(perfilRepository.save(perfil));
    }

    @Override
    @Transactional
    public void cambiarPasswordUsuario(Long id, CambioPasswordRequest request) {
        Perfil objetivo = perfilRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado con ID: " + id));

        Long miId = obtenerPerfilIdSeguro();
        String rolActual = obtenerRolActualSeguro();

        // El ADMIN puede restablecer cualquier cuenta; el CREADOR puede cambiar su propia clave o la de sus alumnos
        if (RolesSistema.CREADOR.equals(rolActual)) {
            boolean esMiCuenta = miId != null && miId.equals(id);
            if (!esMiCuenta) {
                validarPropiedadCreador(objetivo);
            }
        }

        passwordPolicy.validar(request.getNuevaPassword());
        objetivo.setPassword(passwordEncoder.encode(request.getNuevaPassword()));
        perfilRepository.save(objetivo);
    }

    @Override
    @Transactional
    public void cambiarMiPassword(CambioPasswordRequest request) {
        Long miId = obtenerPerfilIdSeguro();
        if (miId == null) {
            throw new AccessDeniedException("Sesión no válida");
        }

        Perfil miPerfil = perfilRepository.findById(miId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado"));

        if (request.getPasswordActual() == null || request.getPasswordActual().isBlank()) {
            throw new IllegalArgumentException("Debe ingresar su contraseña actual para confirmar el cambio");
        }

        if (!passwordEncoder.matches(request.getPasswordActual(), miPerfil.getPassword())) {
            throw new IllegalArgumentException("La contraseña actual ingresada no es correcta");
        }

        passwordPolicy.validar(request.getNuevaPassword());
        miPerfil.setPassword(passwordEncoder.encode(request.getNuevaPassword()));
        perfilRepository.save(miPerfil);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        cambiarEstado(id, false);
    }

    private void validarPropiedadCreador(Perfil objetivo) {
        String rolActual = obtenerRolActualSeguro();
        Long miId = obtenerPerfilIdSeguro();
        if (RolesSistema.CREADOR.equals(rolActual)) {
            boolean esSuAlumno = RolesSistema.ALUMNO.equals(objetivo.getRol())
                    && objetivo.getCreadoPor() != null
                    && objetivo.getCreadoPor().getPerfilId().equals(miId);
            if (!esSuAlumno) {
                throw new AccessDeniedException("Solo puede administrar los alumnos registrados por usted");
            }
        }
    }

    private String obtenerRolActualSeguro() {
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

    private PerfilResponse toResponse(Perfil p) {
        List<String> grupos = (p.getPerfilId() != null && RolesSistema.ALUMNO.equals(p.getRol()))
                ? grupoRepository.findDistinctByAlumnos_PerfilIdAndActivoTrue(p.getPerfilId())
                        .stream()
                        .map(Grupo::getNombre)
                        .toList()
                : Collections.emptyList();

        return PerfilResponse.builder()
                .perfilId(p.getPerfilId())
                .nombreCompleto(p.getNombreCompleto())
                .email(p.getEmail())
                .rol(p.getRol())
                .activo(p.getActivo())
                .creadoPorId(p.getCreadoPor() != null ? p.getCreadoPor().getPerfilId() : null)
                .creadoPorNombre(p.getCreadoPor() != null ? p.getCreadoPor().getNombreCompleto() : "Sistema / Admin")
                .nombresGrupos(grupos)
                .build();
    }
}
