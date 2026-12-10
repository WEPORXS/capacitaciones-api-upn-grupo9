package com.upn.capacitaciones.api.quiz.repository;

import com.upn.capacitaciones.api.quiz.entity.QuizRespuesta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizRespuestaRepository extends JpaRepository<QuizRespuesta, Long> {

    boolean existsBySesion_QuizSesionIdAndParticipante_QuizParticipanteIdAndPregunta_QuizPreguntaId(
            Long sesionId,
            Long participanteId,
            Long preguntaId
    );

    long countBySesion_QuizSesionIdAndPregunta_QuizPreguntaId(Long sesionId, Long preguntaId);

    List<QuizRespuesta> findBySesion_QuizSesionIdAndPregunta_QuizPreguntaId(Long sesionId, Long preguntaId);

    List<QuizRespuesta> findBySesion_QuizSesionId(Long sesionId);
}
