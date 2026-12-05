package com.upn.capacitaciones.api.capacitacion;

import com.upn.capacitaciones.api.capacitacion.dto.CapacitacionRequest;
import com.upn.capacitaciones.api.capacitacion.entity.Auditoria;
import com.upn.capacitaciones.api.capacitacion.repository.AuditoriaRepository;
import com.upn.capacitaciones.api.capacitacion.repository.CapacitacionRepository;
import com.upn.capacitaciones.api.capacitacion.service.CapacitacionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
class CapacitacionTransaccionTest {

    @Autowired
    private CapacitacionService capacitacionService;

    @Autowired
    private CapacitacionRepository capacitacionRepository;

    @MockitoBean
    private AuditoriaRepository auditoriaRepository;

    @Test
    @DisplayName("Debe ejecutar ROLLBACK automático de la capacitación si falla el registro en Auditoría")
    void debeEjecutarRollbackCuandoFallaRegistroAuditoria() {
        String codigoPrueba = "RB-" + (System.currentTimeMillis() % 1000000);

        when(auditoriaRepository.save(any(Auditoria.class)))
                .thenThrow(new RuntimeException("Falla controlada en BD al persistir evento de auditoría"));

        CapacitacionRequest request = CapacitacionRequest.builder()
                .codigo(codigoPrueba)
                .titulo("Curso de Prueba Atomicidad Transaccional")
                .temaPrompt("Validar atomicidad ACID entre tablas capacitacion y auditoria.")
                .nivel("INTERMEDIO")
                .notaMinima(14.0)
                .activo(true)
                .build();

        assertThrows(RuntimeException.class, () -> capacitacionService.crear(request));

        assertFalse(
                capacitacionRepository.existsByCodigoIgnoreCase(codigoPrueba),
                "La capacitación NO debe existir en MySQL tras el ROLLBACK ejecutado por @Transactional"
        );
    }
}
