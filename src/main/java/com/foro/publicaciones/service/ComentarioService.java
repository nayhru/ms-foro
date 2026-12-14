package com.foro.publicaciones.service;

import com.foro.publicaciones.dto.ComentarioRequest;
import com.foro.publicaciones.dto.ComentarioResponse;
import com.foro.publicaciones.dto.ComentarioUpdateRequest;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

public interface ComentarioService {

    List<ComentarioResponse> getComentarios(Long usuarioId);

    List<ComentarioResponse> getComentariosPorTema(Long temaId);

    ComentarioResponse getComentarioById(Long id);

    ComentarioResponse createComentario(ComentarioRequest comentario, Jwt usuario);

    ComentarioResponse updateComentario(Long id, ComentarioUpdateRequest comentario, Jwt usuario);

    void deleteComentario(Long id, Jwt usuario);
}
