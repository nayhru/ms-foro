package com.foro.publicaciones.service;

import com.foro.publicaciones.dto.ComentarioRequest;
import com.foro.publicaciones.dto.ComentarioResponse;
import com.foro.publicaciones.dto.ComentarioUpdateRequest;
import com.foro.publicaciones.exception.RecursoNoEncontradoException;
import com.foro.publicaciones.model.Comentario;
import com.foro.publicaciones.model.Tema;
import com.foro.publicaciones.repository.ComentarioRepository;
import com.foro.publicaciones.repository.TemaRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
public class ComentarioServiceImpl implements ComentarioService {

    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private TemaRepository temaRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ComentarioResponse> getComentarios(Long usuarioId) {
        List<Comentario> comentarios = usuarioId == null
                ? comentarioRepository.findAllByOrderByFechaCreacionAsc()
                : comentarioRepository.findByUsuarioIdOrderByFechaCreacionAsc(usuarioId);
        return comentarios.stream().map(ComentarioResponse::desde).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ComentarioResponse> getComentariosPorTema(Long temaId) {
        buscarTema(temaId);
        return comentarioRepository.findByTemaIdOrderByFechaCreacionAsc(temaId)
                .stream().map(ComentarioResponse::desde).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ComentarioResponse getComentarioById(Long id) {
        return ComentarioResponse.desde(buscarComentario(id));
    }

    @Override
    @Transactional
    public ComentarioResponse createComentario(ComentarioRequest datos, Jwt usuario) {
        Comentario comentario = new Comentario();
        comentario.setContenido(datos.contenido());
        comentario.setTema(buscarTema(datos.temaId()));
        comentario.setUsuarioId(Permisos.idUsuario(usuario));
        comentario.setAutor(usuario.getSubject());
        Comentario guardado = comentarioRepository.save(comentario);
        log.info("Comentario publicado: id={}, temaId={}, autor={}",
                guardado.getId(), datos.temaId(), guardado.getAutor());
        return ComentarioResponse.desde(guardado);
    }

    @Override
    @Transactional
    public ComentarioResponse updateComentario(Long id, ComentarioUpdateRequest datos, Jwt usuario) {
        Comentario comentario = buscarComentario(id);
        Permisos.validarAutorOGestor(comentario.getUsuarioId(), usuario);
        comentario.setContenido(datos.contenido());
        Comentario actualizado = comentarioRepository.saveAndFlush(comentario);
        log.info("Comentario actualizado: id={}, por={}", id, usuario.getSubject());
        return ComentarioResponse.desde(actualizado);
    }

    @Override
    @Transactional
    public void deleteComentario(Long id, Jwt usuario) {
        Comentario comentario = buscarComentario(id);
        Permisos.validarAutorOGestor(comentario.getUsuarioId(), usuario);
        comentarioRepository.delete(comentario);
        log.info("Comentario eliminado: id={}, temaId={}, por={}", id, comentario.getTema().getId(), usuario.getSubject());
    }

    private Comentario buscarComentario(Long id) {
        return comentarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el comentario con id " + id));
    }

    private Tema buscarTema(Long id) {
        return temaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el tema con id " + id));
    }
}
