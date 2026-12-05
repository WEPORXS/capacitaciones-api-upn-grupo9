package com.upn.capacitaciones.api.pregunta.entity;

import com.upn.capacitaciones.api.capacitacion.entity.Capacitacion;
import com.upn.capacitaciones.api.modulo.entity.Modulo;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "pregunta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Pregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "pregunta_id")
    private Long preguntaId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capacitacion_id", nullable = false)
    private Capacitacion capacitacion;

    // Si es NULL pertenece al Examen Final del curso; si tiene valor pertenece a la Práctica de ese Módulo
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "modulo_id")
    private Modulo modulo;

    @Column(name = "enunciado", columnDefinition = "TEXT", nullable = false)
    private String enunciado;

    @Column(name = "opcion_a", length = 255, nullable = false)
    private String opcionA;

    @Column(name = "opcion_b", length = 255, nullable = false)
    private String opcionB;

    @Column(name = "opcion_c", length = 255, nullable = false)
    private String opcionC;

    @Column(name = "opcion_d", length = 255, nullable = false)
    private String opcionD;

    @Column(name = "respuesta_correcta", length = 1, nullable = false)
    private String respuestaCorrecta;

    @Column(name = "justificacion", columnDefinition = "TEXT")
    private String justificacion;

    @Column(name = "activo")
    private Boolean activo;
}
