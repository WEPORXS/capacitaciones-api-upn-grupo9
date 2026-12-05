package com.upn.capacitaciones.api.capacitacion.repository;

import com.upn.capacitaciones.api.capacitacion.entity.Capacitacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CapacitacionRepository extends JpaRepository<Capacitacion, Long> {

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndActivoTrue(String codigo);

    List<Capacitacion> findByCreador_PerfilIdAndActivoTrue(Long creadorId);

    List<Capacitacion> findDistinctByGruposAsignados_GrupoIdAndActivoTrue(Long grupoId);

    // 1. Método derivado paginado (Semana 6)
    Page<Capacitacion> findByActivoTrue(Pageable pageable);

    // 2. Consulta JPQL parametrizada con soporte de Grupos Reutilizables, Paginación y Aislamiento RBAC
    @Query("SELECT c FROM Capacitacion c WHERE c.activo = true " +
           "AND (:creadorId IS NULL OR c.creador.perfilId = :creadorId) " +
           "AND (:esAlumno = false OR " +
           "     (" +
           "       EXISTS (SELECT 1 FROM c.gruposAsignados g JOIN g.alumnos al " +
           "               WHERE g.activo = true AND al.perfilId = :alumnoId)" +
           "     ) OR (" +
           "       NOT EXISTS (SELECT 1 FROM c.gruposAsignados g2 WHERE g2.activo = true) AND (" +
           "         LOWER(COALESCE(c.contenidoResumen, '')) LIKE LOWER(CONCAT('%[ASIGNADO:', :emailAlumno, ']%')) OR " +
           "         ((c.contenidoResumen IS NULL OR c.contenidoResumen NOT LIKE '%[ASIGNADO:%' OR c.contenidoResumen LIKE '%[ASIGNADO:TODOS]%') " +
           "          AND (:instructorAlumnoId IS NULL OR c.creador.perfilId = :instructorAlumnoId))" +
           "       )" +
           "     )) " +
           "AND (:nivel IS NULL OR :nivel = '' OR :nivel = 'TODOS' OR c.nivel = :nivel) " +
           "AND (:texto IS NULL OR :texto = '' OR " +
           "LOWER(c.titulo) LIKE LOWER(CONCAT('%', :texto, '%')) OR " +
           "LOWER(c.codigo) LIKE LOWER(CONCAT('%', :texto, '%')) OR " +
           "LOWER(c.temaPrompt) LIKE LOWER(CONCAT('%', :texto, '%')))")
    Page<Capacitacion> buscarActivas(
            @Param("texto") String texto,
            @Param("nivel") String nivel,
            @Param("creadorId") Long creadorId,
            @Param("esAlumno") boolean esAlumno,
            @Param("alumnoId") Long alumnoId,
            @Param("emailAlumno") String emailAlumno,
            @Param("instructorAlumnoId") Long instructorAlumnoId,
            Pageable pageable);
}
