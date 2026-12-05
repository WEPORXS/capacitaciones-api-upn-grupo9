package com.upn.capacitaciones.api.capacitacion.entity;

import com.upn.capacitaciones.api.grupo.entity.Grupo;
import com.upn.capacitaciones.api.perfil.entity.Perfil;
import com.upn.capacitaciones.api.pregunta.entity.Pregunta;
import jakarta.persistence.*;
import lombok.*;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "capacitacion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Capacitacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "capacitacion_id")
    private Long capacitacionId;

    @Column(name = "codigo", length = 10, nullable = false)
    private String codigo;

    @Column(name = "titulo", length = 200, nullable = false)
    private String titulo;

    @Column(name = "tema_prompt", columnDefinition = "TEXT", nullable = false)
    private String temaPrompt;

    @Column(name = "nivel", length = 20, nullable = false)
    private String nivel;

    @Column(name = "contenido_resumen", columnDefinition = "TEXT")
    private String contenidoResumen;

    @Column(name = "estado", length = 20)
    private String estado;

    @Column(name = "nota_minima")
    private Double notaMinima;

    @Column(name = "activo")
    private Boolean activo;

    // RELACIÓN: Muchas capacitaciones pueden ser creadas por 1 Perfil (Creador)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creador_id")
    private Perfil creador;

    // RELACIÓN INVERSA: 1 Capacitación tiene muchas Preguntas
    @OneToMany(mappedBy = "capacitacion", cascade = CascadeType.ALL)
    private List<Pregunta> preguntas;

    // RELACIÓN N:M REUTILIZABLE: 1 Capacitación puede asignarse a 1 o varios Grupos de Alumnos
    @Builder.Default
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "capacitacion_grupo",
            joinColumns = @JoinColumn(name = "capacitacion_id"),
            inverseJoinColumns = @JoinColumn(name = "grupo_id")
    )
    private Set<Grupo> gruposAsignados = new LinkedHashSet<>();
}
