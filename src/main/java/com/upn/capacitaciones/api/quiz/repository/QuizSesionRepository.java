package com.upn.capacitaciones.api.quiz.repository;

import com.upn.capacitaciones.api.quiz.entity.QuizSesion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuizSesionRepository extends JpaRepository<QuizSesion, Long> {

    Optional<QuizSesion> findByPin(String pin);

    boolean existsByPin(String pin);

    List<QuizSesion> findByCapacitacion_CapacitacionIdOrderByFechaCreacionDesc(Long capacitacionId);

    List<QuizSesion> findAllByOrderByFechaCreacionDesc();
}
