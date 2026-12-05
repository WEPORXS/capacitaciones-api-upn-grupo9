package com.upn.capacitaciones.api.capacitacion.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "auditoria")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "auditoria_id")
    private Long auditoriaId;

    @Column(name = "accion", length = 60, nullable = false)
    private String accion;

    @Column(name = "entidad", length = 60, nullable = false)
    private String entidad;

    @Column(name = "referencia_id")
    private Long referenciaId;

    @Column(name = "detalle", length = 255)
    private String detalle;

    @Column(name = "usuario_email", length = 100)
    private String usuarioEmail;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;
}
