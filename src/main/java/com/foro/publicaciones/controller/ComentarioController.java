package com.foro.publicaciones.controller;

import com.foro.publicaciones.dto.ComentarioRequest;
import com.foro.publicaciones.dto.ComentarioResponse;
import com.foro.publicaciones.dto.ComentarioUpdateRequest;
import com.foro.publicaciones.service.ComentarioService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/comentarios")
public class ComentarioController {

    @Autowired
    private ComentarioService comentarioService;

    @GetMapping
    public List<ComentarioResponse> getComentarios(@RequestParam(required = false) Long usuarioId) {
        return comentarioService.getComentarios(usuarioId);
    }

    @GetMapping("/{id}")
    public ComentarioResponse getComentarioById(@PathVariable Long id) {
        return comentarioService.getComentarioById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ComentarioResponse createComentario(@Valid @RequestBody ComentarioRequest comentario,
                                               @AuthenticationPrincipal Jwt usuario) {
        return comentarioService.createComentario(comentario, usuario);
    }

    @PutMapping("/{id}")
    public ComentarioResponse updateComentario(@PathVariable Long id, @Valid @RequestBody ComentarioUpdateRequest comentario,
                                               @AuthenticationPrincipal Jwt usuario) {
        return comentarioService.updateComentario(id, comentario, usuario);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComentario(@PathVariable Long id, @AuthenticationPrincipal Jwt usuario) {
        comentarioService.deleteComentario(id, usuario);
    }
}
