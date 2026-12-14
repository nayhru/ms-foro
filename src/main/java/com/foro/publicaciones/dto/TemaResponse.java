package com.foro.publicaciones.dto;

import com.foro.publicaciones.model.Tema;

import java.time.LocalDateTime;
import java.util.List;

public record TemaResponse(
        Long id,
        String titulo,
        String contenido,
        Long categoriaId,
        String categoria,
        Long usuarioId,
        String autor,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaActualizacion,
        List<Long> lena) {

    public static TemaResponse desde(Tema tema) {
        return new TemaResponse(
                tema.getId(),
                tema.getTitulo(),
                tema.getContenido(),
                tema.getCategoria().getId(),
                tema.getCategoria().getNombre(),
                tema.getUsuarioId(),
                tema.getAutor(),
                tema.getFechaCreacion(),
                tema.getFechaActualizacion(),
                tema.getLena().stream().sorted().toList());
    }
}
