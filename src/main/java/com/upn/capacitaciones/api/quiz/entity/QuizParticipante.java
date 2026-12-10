package com.upn.capacitaciones.api.quiz.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "quiz_participante")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizParticipante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "quiz_participante_id")
    private Long quizParticipanteId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_sesion_id", nullable = false)
    private QuizSesion sesion;

    @Column(name = "nombre_completo", length = 120, nullable = false)
    private String nombreCompleto;

    @Column(name = "avatar_id", length = 40, nullable = false)
    private String avatarId;

    @Builder.Default
    @Column(name = "puntaje_total", nullable = false)
    private Integer puntajeTotal = 0;

    @Column(name = "token_jugador", length = 64, nullable = false, unique = true)
    private String tokenJugador;

    @Builder.Default
    @Column(name = "fecha_union", nullable = false)
    private LocalDateTime fechaUnion = LocalDateTime.now();
}
