package com.upn.capacitaciones.api.grupo.service;

import com.upn.capacitaciones.api.grupo.dto.GrupoRequest;
import com.upn.capacitaciones.api.grupo.dto.GrupoResponse;

import java.util.List;

public interface GrupoService {
    List<GrupoResponse> listar();
    GrupoResponse obtenerPorId(Long id);
    GrupoResponse crear(GrupoRequest request);
    GrupoResponse actualizar(Long id, GrupoRequest request);
    void eliminar(Long id);
}
