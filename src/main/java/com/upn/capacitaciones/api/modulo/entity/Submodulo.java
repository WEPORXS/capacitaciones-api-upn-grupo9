package com.upn.capacitaciones.api.modulo.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "submodulo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Submodulo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "submodulo_id")
    private Long submoduloId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "modulo_id", nullable = false)
    private Modulo modulo;

    // Si es NULL es nivel 2 (ej. 1.1); si apunta a un 1.1 es nivel 3 (ej. 1.1.1)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submodulo_padre_id")
    private Submodulo submoduloPadre;

    @OneToMany(mappedBy = "submoduloPadre", cascade = CascadeType.ALL)
    private List<Submodulo> submodulosHijos;

    @Column(name = "orden", nullable = false)
    private Integer orden;

    @Column(name = "titulo", length = 180, nullable = false)
    private String titulo;

    @Column(name = "contenido", columnDefinition = "LONGTEXT")
    private String contenido;

    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;

    @Column(name = "video_url", length = 500)
    private String videoUrl;

    @Column(name = "archivos_json", columnDefinition = "TEXT")
    private String archivosJson;

    @Column(name = "activo")
    private Boolean activo;
}
