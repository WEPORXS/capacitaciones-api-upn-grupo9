package com.upn.capacitaciones.api.modulo.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upn.capacitaciones.api.capacitacion.entity.Capacitacion;
import com.upn.capacitaciones.api.capacitacion.repository.CapacitacionRepository;
import com.upn.capacitaciones.api.common.exception.ResourceNotFoundException;
import com.upn.capacitaciones.api.common.security.CurrentUserContext;
import com.upn.capacitaciones.api.common.security.RolesSistema;
import com.upn.capacitaciones.api.modulo.dto.ArchivoAdjuntoDto;
import com.upn.capacitaciones.api.modulo.dto.ModuloRequest;
import com.upn.capacitaciones.api.modulo.dto.ModuloResponse;
import com.upn.capacitaciones.api.modulo.dto.SubmoduloRequest;
import com.upn.capacitaciones.api.modulo.dto.SubmoduloResponse;
import com.upn.capacitaciones.api.modulo.entity.Modulo;
import com.upn.capacitaciones.api.modulo.entity.Submodulo;
import com.upn.capacitaciones.api.modulo.repository.ModuloRepository;
import com.upn.capacitaciones.api.modulo.repository.SubmoduloRepository;
import com.upn.capacitaciones.api.modulo.service.ModuloService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ModuloServiceImpl implements ModuloService {

    private final ModuloRepository moduloRepository;
    private final SubmoduloRepository submoduloRepository;
    private final CapacitacionRepository capacitacionRepository;
    private final CurrentUserContext currentUserContext;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    @Transactional(readOnly = true)
    public List<ModuloResponse> listarPorCapacitacion(Long capacitacionId) {
        Capacitacion cap = capacitacionRepository.findById(capacitacionId)
                .orElseThrow(() -> new ResourceNotFoundException("Capacitación no encontrada con ID: " + capacitacionId));
        validarPropiedadSiEsCreador(cap);

        return moduloRepository.findByCapacitacion_CapacitacionIdAndActivoTrueOrderByOrdenAscModuloIdAsc(capacitacionId)
                .stream()
                .map(this::toModuloResponse)
                .toList();
    }

    @Override
    @Transactional
    public ModuloResponse crearModulo(ModuloRequest request) {
        Capacitacion cap = capacitacionRepository.findById(request.getCapacitacionId())
                .orElseThrow(() -> new ResourceNotFoundException("Capacitación no encontrada con ID: " + request.getCapacitacionId()));
        validarPropiedadSiEsCreador(cap);

        int siguienteOrden = request.getOrden() != null && request.getOrden() > 0
                ? request.getOrden()
                : moduloRepository.countByCapacitacion_CapacitacionIdAndActivoTrue(cap.getCapacitacionId()) + 1;

        Modulo modulo = Modulo.builder()
                .capacitacion(cap)
                .orden(siguienteOrden)
                .titulo(request.getTitulo().trim())
                .descripcion(request.getDescripcion() != null ? request.getDescripcion().trim() : null)
                .tienePractica(Boolean.TRUE.equals(request.getTienePractica()))
                .activo(true)
                .build();

        return toModuloResponse(moduloRepository.save(modulo));
    }

    @Override
    @Transactional
    public ModuloResponse actualizarModulo(Long moduloId, ModuloRequest request) {
        Modulo modulo = moduloRepository.findById(moduloId)
                .orElseThrow(() -> new ResourceNotFoundException("Módulo no encontrado con ID: " + moduloId));
        validarPropiedadSiEsCreador(modulo.getCapacitacion());

        modulo.setTitulo(request.getTitulo().trim());
        if (request.getOrden() != null && request.getOrden() > 0) {
            modulo.setOrden(request.getOrden());
        }
        if (request.getDescripcion() != null) {
            modulo.setDescripcion(request.getDescripcion().trim());
        }
        if (request.getTienePractica() != null) {
            modulo.setTienePractica(request.getTienePractica());
        }

        return toModuloResponse(moduloRepository.save(modulo));
    }

    @Override
    @Transactional
    public void eliminarModulo(Long moduloId) {
        Modulo modulo = moduloRepository.findById(moduloId)
                .orElseThrow(() -> new ResourceNotFoundException("Módulo no encontrado con ID: " + moduloId));
        validarPropiedadSiEsCreador(modulo.getCapacitacion());

        modulo.setActivo(false);
        moduloRepository.save(modulo);
    }

    @Override
    @Transactional
    public SubmoduloResponse crearSubmodulo(Long moduloId, SubmoduloRequest request) {
        Modulo modulo = moduloRepository.findById(moduloId)
                .orElseThrow(() -> new ResourceNotFoundException("Módulo no encontrado con ID: " + moduloId));
        validarPropiedadSiEsCreador(modulo.getCapacitacion());

        Submodulo padre = null;
        int siguienteOrden;

        if (request.getSubmoduloPadreId() != null) {
            padre = submoduloRepository.findById(request.getSubmoduloPadreId())
                    .orElseThrow(() -> new ResourceNotFoundException("Submódulo padre no encontrado"));
            siguienteOrden = request.getOrden() != null && request.getOrden() > 0
                    ? request.getOrden()
                    : submoduloRepository.countBySubmoduloPadre_SubmoduloIdAndActivoTrue(padre.getSubmoduloId()) + 1;
        } else {
            siguienteOrden = request.getOrden() != null && request.getOrden() > 0
                    ? request.getOrden()
                    : submoduloRepository.countByModulo_ModuloIdAndSubmoduloPadreIsNullAndActivoTrue(moduloId) + 1;
        }

        Submodulo sub = Submodulo.builder()
                .modulo(modulo)
                .submoduloPadre(padre)
                .orden(siguienteOrden)
                .titulo(request.getTitulo().trim())
                .contenido(request.getContenido() != null ? request.getContenido().trim() : "")
                .imagenUrl(limpiarUrl(request.getImagenUrl()))
                .videoUrl(limpiarUrl(request.getVideoUrl()))
                .archivosJson(serializarArchivos(request.getArchivosAdjuntos()))
                .activo(true)
                .build();

        return toSubmoduloResponse(submoduloRepository.save(sub));
    }

    @Override
    @Transactional
    public SubmoduloResponse actualizarSubmodulo(Long submoduloId, SubmoduloRequest request) {
        Submodulo sub = submoduloRepository.findById(submoduloId)
                .orElseThrow(() -> new ResourceNotFoundException("Submódulo no encontrado con ID: " + submoduloId));
        validarPropiedadSiEsCreador(sub.getModulo().getCapacitacion());

        sub.setTitulo(request.getTitulo().trim());
        if (request.getOrden() != null && request.getOrden() > 0) {
            sub.setOrden(request.getOrden());
        }
        sub.setContenido(request.getContenido() != null ? request.getContenido().trim() : "");
        sub.setImagenUrl(limpiarUrl(request.getImagenUrl()));
        sub.setVideoUrl(limpiarUrl(request.getVideoUrl()));
        if (request.getArchivosAdjuntos() != null) {
            sub.setArchivosJson(serializarArchivos(request.getArchivosAdjuntos()));
        }

        return toSubmoduloResponse(submoduloRepository.save(sub));
    }

    @Override
    @Transactional
    public void eliminarSubmodulo(Long submoduloId) {
        Submodulo sub = submoduloRepository.findById(submoduloId)
                .orElseThrow(() -> new ResourceNotFoundException("Submódulo no encontrado con ID: " + submoduloId));
        validarPropiedadSiEsCreador(sub.getModulo().getCapacitacion());

        sub.setActivo(false);
        submoduloRepository.save(sub);
    }

    private String serializarArchivos(List<ArchivoAdjuntoDto> lista) {
        if (lista == null || lista.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(lista);
        } catch (Exception e) {
            return null;
        }
    }

    private List<ArchivoAdjuntoDto> deserializarArchivos(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<ArchivoAdjuntoDto>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private String limpiarUrl(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        return url.trim();
    }

    private void validarPropiedadSiEsCreador(Capacitacion cap) {
        try {
            String rol = currentUserContext.getRol();
            Long miId = currentUserContext.getPerfilId();
            if (RolesSistema.CREADOR.equals(rol) && miId != null) {
                if (cap.getCreador() == null || !miId.equals(cap.getCreador().getPerfilId())) {
                    throw new AccessDeniedException("Solo puede gestionar módulos de sus propias capacitaciones");
                }
            }
        } catch (AccessDeniedException ex) {
            throw ex;
        } catch (Exception ignored) {
        }
    }

    private ModuloResponse toModuloResponse(Modulo m) {
        List<SubmoduloResponse> subsRaiz = submoduloRepository
                .findByModulo_ModuloIdAndSubmoduloPadreIsNullAndActivoTrueOrderByOrdenAscSubmoduloIdAsc(m.getModuloId())
                .stream()
                .map(this::toSubmoduloResponse)
                .toList();

        return ModuloResponse.builder()
                .moduloId(m.getModuloId())
                .capacitacionId(m.getCapacitacion().getCapacitacionId())
                .orden(m.getOrden())
                .titulo(m.getTitulo())
                .descripcion(m.getDescripcion())
                .tienePractica(Boolean.TRUE.equals(m.getTienePractica()))
                .activo(m.getActivo())
                .submodulos(subsRaiz)
                .build();
    }

    private SubmoduloResponse toSubmoduloResponse(Submodulo s) {
        List<SubmoduloResponse> hijos = submoduloRepository
                .findBySubmoduloPadre_SubmoduloIdAndActivoTrueOrderByOrdenAscSubmoduloIdAsc(s.getSubmoduloId())
                .stream()
                .map(this::toSubmoduloResponse)
                .toList();

        return SubmoduloResponse.builder()
                .submoduloId(s.getSubmoduloId())
                .moduloId(s.getModulo().getModuloId())
                .submoduloPadreId(s.getSubmoduloPadre() != null ? s.getSubmoduloPadre().getSubmoduloId() : null)
                .orden(s.getOrden())
                .titulo(s.getTitulo())
                .contenido(s.getContenido())
                .imagenUrl(s.getImagenUrl())
                .videoUrl(s.getVideoUrl())
                .activo(s.getActivo())
                .archivosAdjuntos(deserializarArchivos(s.getArchivosJson()))
                .submodulosHijos(hijos)
                .build();
    }
}
