package com.foro.publicaciones.service;

import com.foro.publicaciones.dto.ComentarioRequest;
import com.foro.publicaciones.dto.ComentarioResponse;
import com.foro.publicaciones.dto.ComentarioUpdateRequest;
import com.foro.publicaciones.exception.AccesoDenegadoException;
import com.foro.publicaciones.exception.RecursoNoEncontradoException;
import com.foro.publicaciones.model.Comentario;
import com.foro.publicaciones.model.Tema;
import com.foro.publicaciones.repository.ComentarioRepository;
import com.foro.publicaciones.repository.TemaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Reglas de negocio de comentarios")
class ComentarioServiceImplTest {

    @Mock
    private ComentarioRepository comentarioRepository;

    @Mock
    private TemaRepository temaRepository;

    @InjectMocks
    private ComentarioServiceImpl comentarioService;

    private static Jwt token(long id, String nombre, String rol) {
        return Jwt.withTokenValue("token").header("alg", "HS256")
                .subject(nombre).claim("uid", id).claim("rol", rol).build();
    }

    private static Tema tema(long id) {
        Tema tema = new Tema();
        tema.setId(id);
        return tema;
    }

    private static Comentario comentarioDe(long usuarioId) {
        Comentario comentario = new Comentario();
        comentario.setId(20L);
        comentario.setContenido("Contenido original");
        comentario.setUsuarioId(usuarioId);
        comentario.setAutor("camila");
        comentario.setTema(tema(10));
        return comentario;
    }

    @Test
    @DisplayName("Sin filtro de usuario lista todos los comentarios")
    void sinFiltroListaTodos() {
        when(comentarioRepository.findAllByOrderByFechaCreacionAsc()).thenReturn(List.of(comentarioDe(3)));

        List<ComentarioResponse> comentarios = comentarioService.getComentarios(null);

        assertEquals(1, comentarios.size());
        assertEquals(10L, comentarios.get(0).temaId());
        verify(comentarioRepository, never()).findByUsuarioIdOrderByFechaCreacionAsc(any());
    }

    @Test
    @DisplayName("Con filtro de usuario lista solo sus comentarios")
    void conFiltroListaLosDelUsuario() {
        when(comentarioRepository.findByUsuarioIdOrderByFechaCreacionAsc(3L)).thenReturn(List.of(comentarioDe(3)));

        List<ComentarioResponse> comentarios = comentarioService.getComentarios(3L);

        assertEquals(3L, comentarios.get(0).usuarioId());
        verify(comentarioRepository, never()).findAllByOrderByFechaCreacionAsc();
    }

    @Test
    @DisplayName("Lista los comentarios de un tema existente")
    void listaComentariosDeUnTema() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema(10)));
        when(comentarioRepository.findByTemaIdOrderByFechaCreacionAsc(10L))
                .thenReturn(List.of(comentarioDe(3), comentarioDe(4)));

        assertEquals(2, comentarioService.getComentariosPorTema(10L).size());
    }

    @Test
    @DisplayName("No lista comentarios de un tema inexistente")
    void noListaComentariosDeTemaInexistente() {
        when(temaRepository.findById(99L)).thenReturn(Optional.empty());

        RecursoNoEncontradoException error = assertThrows(RecursoNoEncontradoException.class,
                () -> comentarioService.getComentariosPorTema(99L));
        assertEquals("No existe el tema con id 99", error.getMessage());
    }

    @Test
    @DisplayName("Devuelve un comentario existente por su id")
    void devuelveComentarioPorId() {
        when(comentarioRepository.findById(20L)).thenReturn(Optional.of(comentarioDe(3)));

        ComentarioResponse respuesta = comentarioService.getComentarioById(20L);

        assertEquals(20L, respuesta.id());
        assertEquals("Contenido original", respuesta.contenido());
    }

    @Test
    @DisplayName("Lanza no encontrado si el comentario no existe")
    void lanzaNoEncontradoSiComentarioNoExiste() {
        when(comentarioRepository.findById(77L)).thenReturn(Optional.empty());

        RecursoNoEncontradoException error = assertThrows(RecursoNoEncontradoException.class,
                () -> comentarioService.getComentarioById(77L));
        assertEquals("No existe el comentario con id 77", error.getMessage());
    }

    @Test
    @DisplayName("Al comentar, el autor y su id se toman del token")
    void creaComentarioConAutorDelToken() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema(10)));
        when(comentarioRepository.save(any(Comentario.class))).thenAnswer(llamada -> llamada.getArgument(0));

        ComentarioResponse creado = comentarioService.createComentario(
                new ComentarioRequest("Buen aporte", 10L), token(4, "diego", "USUARIO"));

        assertEquals("diego", creado.autor());
        assertEquals(4L, creado.usuarioId());
        assertEquals(10L, creado.temaId());
        assertEquals("Buen aporte", creado.contenido());
    }

    @Test
    @DisplayName("No permite comentar en un tema inexistente")
    void noComentaEnTemaInexistente() {
        when(temaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> comentarioService.createComentario(
                new ComentarioRequest("Hola", 99L), token(4, "diego", "USUARIO")));
        verify(comentarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("El autor puede editar su propio comentario")
    void elAutorEditaSuComentario() {
        Comentario comentario = comentarioDe(3);
        when(comentarioRepository.findById(20L)).thenReturn(Optional.of(comentario));
        when(comentarioRepository.saveAndFlush(comentario)).thenReturn(comentario);

        ComentarioResponse respuesta = comentarioService.updateComentario(20L,
                new ComentarioUpdateRequest("Contenido editado"), token(3, "camila", "USUARIO"));

        assertEquals("Contenido editado", respuesta.contenido());
    }

    @Test
    @DisplayName("Un ADMIN puede editar comentarios ajenos")
    void unAdminEditaComentariosAjenos() {
        Comentario comentario = comentarioDe(3);
        when(comentarioRepository.findById(20L)).thenReturn(Optional.of(comentario));
        when(comentarioRepository.saveAndFlush(comentario)).thenReturn(comentario);

        ComentarioResponse respuesta = comentarioService.updateComentario(20L,
                new ComentarioUpdateRequest("Moderado"), token(1, "admin", "ADMIN"));

        assertEquals("Moderado", respuesta.contenido());
    }

    @Test
    @DisplayName("Un usuario comun no puede editar comentarios ajenos")
    void unUsuarioNoEditaComentariosAjenos() {
        Comentario comentario = comentarioDe(3);
        when(comentarioRepository.findById(20L)).thenReturn(Optional.of(comentario));

        assertThrows(AccesoDenegadoException.class, () -> comentarioService.updateComentario(20L,
                new ComentarioUpdateRequest("Intento"), token(4, "diego", "USUARIO")));
        assertEquals("Contenido original", comentario.getContenido());
        verify(comentarioRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("No edita un comentario inexistente")
    void noEditaComentarioInexistente() {
        when(comentarioRepository.findById(77L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> comentarioService.updateComentario(77L,
                new ComentarioUpdateRequest("Nada"), token(3, "camila", "USUARIO")));
    }

    @Test
    @DisplayName("El autor puede eliminar su comentario")
    void elAutorEliminaSuComentario() {
        Comentario comentario = comentarioDe(3);
        when(comentarioRepository.findById(20L)).thenReturn(Optional.of(comentario));

        comentarioService.deleteComentario(20L, token(3, "camila", "USUARIO"));

        verify(comentarioRepository).delete(comentario);
    }

    @Test
    @DisplayName("Un MODERADOR puede eliminar comentarios ajenos")
    void unModeradorEliminaComentariosAjenos() {
        Comentario comentario = comentarioDe(3);
        when(comentarioRepository.findById(20L)).thenReturn(Optional.of(comentario));

        comentarioService.deleteComentario(20L, token(2, "moderador", "MODERADOR"));

        verify(comentarioRepository).delete(comentario);
    }

    @Test
    @DisplayName("Un usuario comun no puede eliminar comentarios ajenos")
    void unUsuarioNoEliminaComentariosAjenos() {
        when(comentarioRepository.findById(20L)).thenReturn(Optional.of(comentarioDe(3)));

        AccesoDenegadoException error = assertThrows(AccesoDenegadoException.class,
                () -> comentarioService.deleteComentario(20L, token(4, "diego", "USUARIO")));
        assertTrue(error.getMessage().contains("MODERADOR"));
        verify(comentarioRepository, never()).delete(any());
    }
}
