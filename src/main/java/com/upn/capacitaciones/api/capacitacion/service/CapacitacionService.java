package com.upn.capacitaciones.api.capacitacion.service;

import com.upn.capacitaciones.api.capacitacion.dto.CapacitacionRequest;
import com.upn.capacitaciones.api.capacitacion.dto.CapacitacionResponse;
import com.upn.capacitaciones.api.capacitacion.entity.Auditoria;
import org.springframework.data.domain.Page;

import java.util.List;

public interface CapacitacionService {
    List<CapacitacionResponse> listar();
    Page<CapacitacionResponse> listarPaginado(int page, int size, String texto, String nivel, String sortBy);
    CapacitacionResponse obtenerPorId(Long id);
    CapacitacionResponse crear(CapacitacionRequest request);
    List<Auditoria> listarAuditorias();
    CapacitacionResponse actualizar(Long id, CapacitacionRequest request);
    void eliminar(Long id);
}
