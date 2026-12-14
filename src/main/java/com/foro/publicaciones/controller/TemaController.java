package com.foro.publicaciones.controller;

import com.foro.publicaciones.dto.ComentarioResponse;
import com.foro.publicaciones.dto.TemaDetalleResponse;
import com.foro.publicaciones.dto.TemaRequest;
import com.foro.publicaciones.dto.TemaResponse;
import com.foro.publicaciones.service.ComentarioService;
import com.foro.publicaciones.service.TemaService;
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
@RequestMapping("/api/temas")
public class TemaController {

    @Autowired
    private TemaService temaService;

    @Autowired
    private ComentarioService comentarioService;

    @GetMapping
    public List<TemaResponse> buscarTemas(@RequestParam(required = false) Long categoriaId,
                                          @RequestParam(required = false) String autor,
                                          @RequestParam(required = false) String texto) {
        return temaService.buscarTemas(categoriaId, autor, texto);
    }

    @GetMapping("/recientes")
    public List<TemaResponse> getTemasRecientes() {
        return temaService.getTemasRecientes();
    }

    @GetMapping("/{id}")
    public TemaDetalleResponse getTemaById(@PathVariable Long id) {
        return temaService.getTemaById(id);
    }

    @GetMapping("/{id}/comentarios")
    public List<ComentarioResponse> getComentariosDelTema(@PathVariable Long id) {
        return comentarioService.getComentariosPorTema(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TemaResponse createTema(@Valid @RequestBody TemaRequest tema, @AuthenticationPrincipal Jwt usuario) {
        return temaService.createTema(tema, usuario);
    }

    @PutMapping("/{id}")
    public TemaResponse updateTema(@PathVariable Long id, @Valid @RequestBody TemaRequest tema,
                                   @AuthenticationPrincipal Jwt usuario) {
        return temaService.updateTema(id, tema, usuario);
    }

    @PostMapping("/{id}/lena")
    public TemaResponse echarLena(@PathVariable Long id, @AuthenticationPrincipal Jwt usuario) {
        return temaService.echarLena(id, usuario);
    }

    @DeleteMapping("/{id}/lena")
    public TemaResponse quitarLena(@PathVariable Long id, @AuthenticationPrincipal Jwt usuario) {
        return temaService.quitarLena(id, usuario);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTema(@PathVariable Long id, @AuthenticationPrincipal Jwt usuario) {
        temaService.deleteTema(id, usuario);
    }
}
