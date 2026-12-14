package com.foro.publicaciones.service;

import com.foro.publicaciones.dto.TemaDetalleResponse;
import com.foro.publicaciones.dto.TemaRequest;
import com.foro.publicaciones.dto.TemaResponse;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

public interface TemaService {

    List<TemaResponse> buscarTemas(Long categoriaId, String autor, String texto);

    List<TemaResponse> getTemasRecientes();

    TemaDetalleResponse getTemaById(Long id);

    TemaResponse createTema(TemaRequest tema, Jwt usuario);

    TemaResponse updateTema(Long id, TemaRequest tema, Jwt usuario);

    void deleteTema(Long id, Jwt usuario);

    TemaResponse echarLena(Long id, Jwt usuario);

    TemaResponse quitarLena(Long id, Jwt usuario);
}
