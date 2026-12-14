package com.foro.publicaciones.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CategoriaRequest(
        @NotBlank(message = "El nombre de la categoria es obligatorio")
        @Size(max = 60, message = "El nombre no puede superar los 60 caracteres")
        String nombre,

        @Size(max = 200, message = "La descripcion no puede superar los 200 caracteres")
        String descripcion,

        @Size(max = 40, message = "El icono no puede superar los 40 caracteres")
        @Pattern(regexp = "^bi-[a-z0-9-]+$", message = "El icono debe ser una clase de Bootstrap Icons, por ejemplo bi-cpu")
        String icono) {
}
