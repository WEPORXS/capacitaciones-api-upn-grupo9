package com.upn.capacitaciones.api.quiz.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "quiz_respuesta",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_quiz_resp_sesion_participante_pregunta",
                columnNames = {"quiz_sesion_id", "quiz_participante_id", "quiz_pregunta_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizRespuesta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "quiz_respuesta_id")
    private Long quizRespuestaId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_sesion_id", nullable = false)
    private QuizSesion sesion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_participante_id", nullable = false)
    private QuizParticipante participante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_pregunta_id", nullable = false)
    private QuizPregunta pregunta;

    @Column(name = "opcion_marcada", length = 1, nullable = false)
    private String opcionMarcada;

    @Column(name = "es_correcta", nullable = false)
    private Boolean esCorrecta;

    @Column(name = "tiempo_ms", nullable = false)
    private Long tiempoMs;

    @Builder.Default
    @Column(name = "puntos_obtenidos", nullable = false)
    private Integer puntosObtenidos = 0;

    @Builder.Default
    @Column(name = "fecha_respuesta", nullable = false)
    private LocalDateTime fechaRespuesta = LocalDateTime.now();
}
