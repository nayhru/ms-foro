package com.foro.publicaciones.dto;

import com.foro.publicaciones.model.Comentario;

import java.time.LocalDateTime;

public record ComentarioResponse(
        Long id,
        Long temaId,
        String contenido,
        Long usuarioId,
        String autor,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaActualizacion) {

    public static ComentarioResponse desde(Comentario comentario) {
        return new ComentarioResponse(
                comentario.getId(),
                comentario.getTema().getId(),
                comentario.getContenido(),
                comentario.getUsuarioId(),
                comentario.getAutor(),
                comentario.getFechaCreacion(),
                comentario.getFechaActualizacion());
    }
}
