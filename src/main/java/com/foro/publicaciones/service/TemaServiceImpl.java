package com.foro.publicaciones.service;

import com.foro.publicaciones.dto.TemaDetalleResponse;
import com.foro.publicaciones.dto.TemaRequest;
import com.foro.publicaciones.dto.TemaResponse;
import com.foro.publicaciones.exception.RecursoNoEncontradoException;
import com.foro.publicaciones.model.Categoria;
import com.foro.publicaciones.model.Tema;
import com.foro.publicaciones.repository.CategoriaRepository;
import com.foro.publicaciones.repository.TemaRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
public class TemaServiceImpl implements TemaService {

    @Autowired
    private TemaRepository temaRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Override
    @Transactional(readOnly = true)
    public List<TemaResponse> buscarTemas(Long categoriaId, String autor, String texto) {
        List<TemaResponse> temas = temaRepository.buscar(categoriaId, vacioANulo(autor), vacioANulo(texto))
                .stream().map(TemaResponse::desde).toList();
        log.debug("Busqueda de temas: categoriaId={}, autor={}, texto={}, resultados={}",
                categoriaId, autor, texto, temas.size());
        return temas;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TemaResponse> getTemasRecientes() {
        return temaRepository.findTop5ByOrderByFechaCreacionDesc().stream().map(TemaResponse::desde).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TemaDetalleResponse getTemaById(Long id) {
        return TemaDetalleResponse.desde(buscarTema(id));
    }

    @Override
    @Transactional
    public TemaResponse createTema(TemaRequest datos, Jwt usuario) {
        Tema tema = new Tema();
        tema.setTitulo(datos.titulo());
        tema.setContenido(datos.contenido());
        tema.setCategoria(buscarCategoria(datos.categoriaId()));
        tema.setUsuarioId(Permisos.idUsuario(usuario));
        tema.setAutor(usuario.getSubject());
        Tema guardado = temaRepository.save(tema);
        log.info("Tema publicado: id={}, autor={}, categoria={}",
                guardado.getId(), guardado.getAutor(), guardado.getCategoria().getNombre());
        return TemaResponse.desde(guardado);
    }

    @Override
    @Transactional
    public TemaResponse updateTema(Long id, TemaRequest datos, Jwt usuario) {
        Tema tema = buscarTema(id);
        Permisos.validarAutorOGestor(tema.getUsuarioId(), usuario);
        tema.setTitulo(datos.titulo());
        tema.setContenido(datos.contenido());
        tema.setCategoria(buscarCategoria(datos.categoriaId()));
        Tema actualizado = temaRepository.saveAndFlush(tema);
        log.info("Tema actualizado: id={}, por={}", id, usuario.getSubject());
        return TemaResponse.desde(actualizado);
    }

    @Override
    @Transactional
    public void deleteTema(Long id, Jwt usuario) {
        Tema tema = buscarTema(id);
        Permisos.validarAutorOGestor(tema.getUsuarioId(), usuario);
        int comentarios = tema.getComentarios().size();
        temaRepository.delete(tema);
        log.info("Tema eliminado: id={}, por={}, comentariosEliminados={}", id, usuario.getSubject(), comentarios);
    }

    private Tema buscarTema(Long id) {
        return temaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el tema con id " + id));
    }

    @Override
    @Transactional
    public TemaResponse echarLena(Long id, Jwt usuario) {
        Tema tema = buscarTema(id);
        // Es un Set: si el usuario ya habia echado lena no se duplica
        boolean nueva = tema.getLena().add(Permisos.idUsuario(usuario));
        Tema actualizado = temaRepository.saveAndFlush(tema);
        log.info("Lena en tema: id={}, por={}, nueva={}, total={}", id, usuario.getSubject(), nueva,
                actualizado.getLena().size());
        return TemaResponse.desde(actualizado);
    }

    @Override
    @Transactional
    public TemaResponse quitarLena(Long id, Jwt usuario) {
        Tema tema = buscarTema(id);
        tema.getLena().remove(Permisos.idUsuario(usuario));
        Tema actualizado = temaRepository.saveAndFlush(tema);
        log.info("Lena retirada del tema: id={}, por={}, total={}", id, usuario.getSubject(),
                actualizado.getLena().size());
        return TemaResponse.desde(actualizado);
    }

    private Categoria buscarCategoria(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoria con id " + id));
    }

    private String vacioANulo(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}
