package com.upn.capacitaciones.api.quiz.repository;

import com.upn.capacitaciones.api.quiz.entity.QuizParticipante;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuizParticipanteRepository extends JpaRepository<QuizParticipante, Long> {

    List<QuizParticipante> findBySesion_QuizSesionIdOrderByPuntajeTotalDescFechaUnionAsc(Long sesionId);

    Optional<QuizParticipante> findByTokenJugador(String tokenJugador);

    long countBySesion_QuizSesionId(Long sesionId);
}
