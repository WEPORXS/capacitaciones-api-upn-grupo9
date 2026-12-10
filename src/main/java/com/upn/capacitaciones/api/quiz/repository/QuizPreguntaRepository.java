package com.upn.capacitaciones.api.quiz.repository;

import com.upn.capacitaciones.api.quiz.entity.QuizPregunta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizPreguntaRepository extends JpaRepository<QuizPregunta, Long> {

    List<QuizPregunta> findByCapacitacion_CapacitacionIdAndActivoTrueOrderByOrdenAscQuizPreguntaIdAsc(Long capacitacionId);

    long countByCapacitacion_CapacitacionIdAndActivoTrue(Long capacitacionId);
}
