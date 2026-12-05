package com.upn.capacitaciones.api.modulo.repository;

import com.upn.capacitaciones.api.modulo.entity.Modulo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ModuloRepository extends JpaRepository<Modulo, Long> {

    List<Modulo> findByCapacitacion_CapacitacionIdAndActivoTrueOrderByOrdenAscModuloIdAsc(Long capacitacionId);

    int countByCapacitacion_CapacitacionIdAndActivoTrue(Long capacitacionId);
}
