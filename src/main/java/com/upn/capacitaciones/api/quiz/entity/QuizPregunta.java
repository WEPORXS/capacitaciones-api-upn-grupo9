package com.upn.capacitaciones.api.quiz.entity;

import com.upn.capacitaciones.api.capacitacion.entity.Capacitacion;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "quiz_pregunta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizPregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "quiz_pregunta_id")
    private Long quizPreguntaId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capacitacion_id", nullable = false)
    private Capacitacion capacitacion;

    @Column(name = "enunciado", columnDefinition = "TEXT", nullable = false)
    private String enunciado;

    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;

    @Builder.Default
    @Column(name = "cantidad_opciones", nullable = false)
    private Integer cantidadOpciones = 4;

    @Column(name = "opcion_a", length = 300, nullable = false)
    private String opcionA;

    @Column(name = "opcion_b", length = 300, nullable = false)
    private String opcionB;

    @Column(name = "opcion_c", length = 300)
    private String opcionC;

    @Column(name = "opcion_d", length = 300)
    private String opcionD;

    @Column(name = "respuesta_correcta", length = 1, nullable = false)
    private String respuestaCorrecta;

    @Builder.Default
    @Column(name = "tiempo_segundos", nullable = false)
    private Integer tiempoSegundos = 10;

    @Builder.Default
    @Column(name = "orden", nullable = false)
    private Integer orden = 1;

    @Builder.Default
    @Column(name = "activo", nullable = false)
    private Boolean activo = true;
}
