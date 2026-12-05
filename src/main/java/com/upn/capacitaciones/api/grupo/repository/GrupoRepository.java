package com.upn.capacitaciones.api.grupo.repository;

import com.upn.capacitaciones.api.grupo.entity.Grupo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface GrupoRepository extends JpaRepository<Grupo, Long> {

    List<Grupo> findByActivoTrueOrderByFechaCreacionDesc();

    List<Grupo> findByCreador_PerfilIdAndActivoTrueOrderByFechaCreacionDesc(Long creadorId);

    List<Grupo> findAllByGrupoIdInAndActivoTrue(Collection<Long> ids);

    List<Grupo> findDistinctByAlumnos_PerfilIdAndActivoTrue(Long alumnoId);
}
