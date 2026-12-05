package com.upn.capacitaciones.api.modulo.repository;

import com.upn.capacitaciones.api.modulo.entity.Submodulo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubmoduloRepository extends JpaRepository<Submodulo, Long> {

    List<Submodulo> findByModulo_ModuloIdAndSubmoduloPadreIsNullAndActivoTrueOrderByOrdenAscSubmoduloIdAsc(Long moduloId);

    List<Submodulo> findBySubmoduloPadre_SubmoduloIdAndActivoTrueOrderByOrdenAscSubmoduloIdAsc(Long padreId);

    int countByModulo_ModuloIdAndSubmoduloPadreIsNullAndActivoTrue(Long moduloId);

    int countBySubmoduloPadre_SubmoduloIdAndActivoTrue(Long padreId);
}
