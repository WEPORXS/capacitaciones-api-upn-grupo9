package com.upn.capacitaciones.api.quiz.entity;

import com.upn.capacitaciones.api.capacitacion.entity.Capacitacion;
import com.upn.capacitaciones.api.perfil.entity.Perfil;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "quiz_sesion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizSesion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "quiz_sesion_id")
    private Long quizSesionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capacitacion_id", nullable = false)
    private Capacitacion capacitacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creador_id")
    private Perfil creador;

    @Column(name = "pin", length = 10, nullable = false, unique = true)
    private String pin;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", length = 25, nullable = false)
    private EstadoQuizSesion estado = EstadoQuizSesion.LOBBY;

    @Builder.Default
    @Column(name = "pregunta_actual_idx", nullable = false)
    private Integer preguntaActualIdx = -1;

    @Column(name = "pregunta_inicio_ms")
    private Long preguntaInicioMs;

    @Builder.Default
    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    @Column(name = "fecha_fin")
    private LocalDateTime fechaFin;
}
