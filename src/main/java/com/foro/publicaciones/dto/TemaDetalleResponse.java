package com.foro.publicaciones.dto;

import com.foro.publicaciones.model.Tema;

import java.util.List;

public record TemaDetalleResponse(TemaResponse tema, int totalComentarios, List<ComentarioResponse> comentarios) {

    public static TemaDetalleResponse desde(Tema tema) {
        List<ComentarioResponse> comentarios = tema.getComentarios().stream().map(ComentarioResponse::desde).toList();
        return new TemaDetalleResponse(TemaResponse.desde(tema), comentarios.size(), comentarios);
    }
}
