package com.upn.capacitaciones.api.quiz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizUnirseRequest {

    @NotBlank(message = "Ingrese el PIN de la sala")
    @Size(min = 4, max = 10, message = "PIN inválido")
    private String pin;

    @NotBlank(message = "Ingrese su nombre completo")
    @Size(min = 2, max = 120, message = "El nombre debe tener entre 2 y 120 caracteres")
    private String nombreCompleto;

    /** Opcional: si el móvil recargó la página, envía su token previo para reconectar sin duplicarse */
    private String tokenJugador;
}
