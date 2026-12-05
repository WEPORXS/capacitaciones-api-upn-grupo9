package com.upn.capacitaciones.api.modulo.service;

import com.upn.capacitaciones.api.modulo.dto.ModuloRequest;
import com.upn.capacitaciones.api.modulo.dto.ModuloResponse;
import com.upn.capacitaciones.api.modulo.dto.SubmoduloRequest;
import com.upn.capacitaciones.api.modulo.dto.SubmoduloResponse;

import java.util.List;

public interface ModuloService {
    List<ModuloResponse> listarPorCapacitacion(Long capacitacionId);
    ModuloResponse crearModulo(ModuloRequest request);
    ModuloResponse actualizarModulo(Long moduloId, ModuloRequest request);
    void eliminarModulo(Long moduloId);
    SubmoduloResponse crearSubmodulo(Long moduloId, SubmoduloRequest request);
    SubmoduloResponse actualizarSubmodulo(Long submoduloId, SubmoduloRequest request);
    void eliminarSubmodulo(Long submoduloId);
}
