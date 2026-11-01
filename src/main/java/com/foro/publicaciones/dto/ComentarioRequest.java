package com.foro.publicaciones.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ComentarioRequest(
        @NotBlank(message = "El contenido es obligatorio")
        @Size(max = 2000, message = "El comentario no puede superar los 2000 caracteres")
        String contenido,

        @NotNull(message = "El tema es obligatorio")
        Long temaId) {
}
