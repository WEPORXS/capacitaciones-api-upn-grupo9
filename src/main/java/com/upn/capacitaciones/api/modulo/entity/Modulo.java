package com.upn.capacitaciones.api.modulo.entity;

import com.upn.capacitaciones.api.capacitacion.entity.Capacitacion;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "modulo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Modulo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "modulo_id")
    private Long moduloId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "capacitacion_id", nullable = false)
    private Capacitacion capacitacion;

    @Column(name = "orden", nullable = false)
    private Integer orden;

    @Column(name = "titulo", length = 180, nullable = false)
    private String titulo;

    @Column(name = "descripcion", length = 300)
    private String descripcion;

    @Column(name = "tiene_practica")
    private Boolean tienePractica;

    @Column(name = "activo")
    private Boolean activo;

    @OneToMany(mappedBy = "modulo", cascade = CascadeType.ALL)
    private List<Submodulo> submodulos;
}
