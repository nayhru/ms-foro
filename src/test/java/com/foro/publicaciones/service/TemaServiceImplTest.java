package com.foro.publicaciones.service;

import com.foro.publicaciones.dto.TemaDetalleResponse;
import com.foro.publicaciones.dto.TemaRequest;
import com.foro.publicaciones.dto.TemaResponse;
import com.foro.publicaciones.exception.AccesoDenegadoException;
import com.foro.publicaciones.exception.RecursoNoEncontradoException;
import com.foro.publicaciones.model.Categoria;
import com.foro.publicaciones.model.Comentario;
import com.foro.publicaciones.model.Tema;
import com.foro.publicaciones.repository.CategoriaRepository;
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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Reglas de negocio de temas")
class TemaServiceImplTest {

    @Mock
    private TemaRepository temaRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private TemaServiceImpl temaService;

    private static Jwt token(long id, String nombre, String rol) {
        return Jwt.withTokenValue("token").header("alg", "HS256")
                .subject(nombre).claim("uid", id).claim("rol", rol).build();
    }

    private static Tema temaDe(long usuarioId) {
        Tema tema = new Tema();
        tema.setId(10L);
        tema.setUsuarioId(usuarioId);
        tema.setCategoria(new Categoria());
        return tema;
    }

    @Test
    @DisplayName("El autor del tema se toma del token y no del cuerpo")
    void elAutorSeTomaDelTokenYNoDelCuerpo() {
        Categoria categoria = new Categoria();
        categoria.setNombre("Tecnologia");
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));
        when(temaRepository.save(any(Tema.class))).thenAnswer(llamada -> llamada.getArgument(0));

        TemaResponse creado = temaService.createTema(new TemaRequest("Titulo", "Contenido", 1L), token(3, "camila", "USUARIO"));

        assertEquals("camila", creado.autor());
        assertEquals(3L, creado.usuarioId());
    }

    @Test
    @DisplayName("No publica un tema en una categoria inexistente")
    void noPublicaEnCategoriaInexistente() {
        when(categoriaRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> temaService.createTema(new TemaRequest("Titulo", "Contenido", 9L), token(3, "camila", "USUARIO")));
    }

    @Test
    @DisplayName("Un usuario comun no elimina temas ajenos")
    void unUsuarioNoEliminaTemasAjenos() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(temaDe(3)));

        assertThrows(AccesoDenegadoException.class, () -> temaService.deleteTema(10L, token(4, "diego", "USUARIO")));
        verify(temaRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Un MODERADOR puede eliminar temas ajenos")
    void unModeradorPuedeEliminarTemasAjenos() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(temaDe(3)));

        assertDoesNotThrow(() -> temaService.deleteTema(10L, token(2, "moderador", "MODERADOR")));
        verify(temaRepository).delete(any(Tema.class));
    }

    @Test
    @DisplayName("La busqueda convierte filtros vacios en nulos y recorta espacios")
    void laBusquedaConvierteFiltrosVaciosEnNulos() {
        when(temaRepository.buscar(null, null, "java")).thenReturn(List.of());

        temaService.buscarTemas(null, "  ", " java ");

        verify(temaRepository).buscar(null, null, "java");
    }

    @Test
    @DisplayName("Echar lena dos veces no la duplica")
    void echarLenaDosVecesNoLaDuplica() {
        Tema tema = temaDe(3);
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema));
        when(temaRepository.saveAndFlush(tema)).thenReturn(tema);

        temaService.echarLena(10L, token(4, "diego", "USUARIO"));
        TemaResponse respuesta = temaService.echarLena(10L, token(4, "diego", "USUARIO"));

        assertEquals(List.of(4L), respuesta.lena());
    }

    @Test
    @DisplayName("Quitar lena saca solo al usuario del token")
    void quitarLenaSacaSoloAlUsuarioDelToken() {
        Tema tema = temaDe(3);
        tema.getLena().addAll(List.of(4L, 5L));
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema));
        when(temaRepository.saveAndFlush(tema)).thenReturn(tema);

        TemaResponse respuesta = temaService.quitarLena(10L, token(4, "diego", "USUARIO"));

        assertEquals(List.of(5L), respuesta.lena());
    }

    @Test
    @DisplayName("No se echa lena a un tema inexistente")
    void noSeEchaLenaATemaInexistente() {
        when(temaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> temaService.echarLena(99L, token(4, "diego", "USUARIO")));
    }

    @Test
    @DisplayName("No se quita lena de un tema inexistente")
    void noSeQuitaLenaDeTemaInexistente() {
        when(temaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> temaService.quitarLena(99L, token(4, "diego", "USUARIO")));
        verify(temaRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("La busqueda con filtros nulos los envia nulos y mapea los resultados")
    void laBusquedaConFiltrosNulosMapeaResultados() {
        when(temaRepository.buscar(1L, null, null)).thenReturn(List.of(temaDe(3)));

        List<TemaResponse> temas = temaService.buscarTemas(1L, null, null);

        assertEquals(1, temas.size());
        assertEquals(10L, temas.get(0).id());
    }

    @Test
    @DisplayName("Los temas recientes se mapean a la respuesta")
    void losTemasRecientesSeMapean() {
        when(temaRepository.findTop5ByOrderByFechaCreacionDesc()).thenReturn(List.of(temaDe(3), temaDe(4)));

        List<TemaResponse> recientes = temaService.getTemasRecientes();

        assertEquals(2, recientes.size());
        assertEquals(4L, recientes.get(1).usuarioId());
    }

    @Test
    @DisplayName("El detalle de un tema incluye sus comentarios")
    void elDetalleIncluyeComentarios() {
        Tema tema = temaDe(3);
        Comentario comentario = new Comentario();
        comentario.setId(20L);
        comentario.setTema(tema);
        tema.getComentarios().add(comentario);
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema));

        TemaDetalleResponse detalle = temaService.getTemaById(10L);

        assertEquals(10L, detalle.tema().id());
        assertEquals(1, detalle.totalComentarios());
        assertEquals(20L, detalle.comentarios().get(0).id());
    }

    @Test
    @DisplayName("El detalle de un tema inexistente lanza no encontrado")
    void elDetalleDeTemaInexistenteLanzaNoEncontrado() {
        when(temaRepository.findById(99L)).thenReturn(Optional.empty());

        RecursoNoEncontradoException error = assertThrows(RecursoNoEncontradoException.class,
                () -> temaService.getTemaById(99L));
        assertEquals("No existe el tema con id 99", error.getMessage());
    }

    @Test
    @DisplayName("El autor puede editar su tema y cambiarlo de categoria")
    void elAutorEditaSuTema() {
        Tema tema = temaDe(3);
        Categoria nueva = new Categoria();
        nueva.setId(2L);
        nueva.setNombre("Ciencia");
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema));
        when(categoriaRepository.findById(2L)).thenReturn(Optional.of(nueva));
        when(temaRepository.saveAndFlush(tema)).thenReturn(tema);

        TemaResponse respuesta = temaService.updateTema(10L,
                new TemaRequest("Nuevo titulo", "Nuevo contenido", 2L), token(3, "camila", "USUARIO"));

        assertEquals("Nuevo titulo", respuesta.titulo());
        assertEquals("Nuevo contenido", respuesta.contenido());
        assertEquals("Ciencia", respuesta.categoria());
    }

    @Test
    @DisplayName("Un ADMIN puede editar temas ajenos")
    void unAdminEditaTemasAjenos() {
        Tema tema = temaDe(3);
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema));
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(new Categoria()));
        when(temaRepository.saveAndFlush(tema)).thenReturn(tema);

        assertDoesNotThrow(() -> temaService.updateTema(10L,
                new TemaRequest("Titulo moderado", "Contenido", 1L), token(1, "admin", "ADMIN")));
    }

    @Test
    @DisplayName("Un usuario comun no puede editar temas ajenos")
    void unUsuarioNoEditaTemasAjenos() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(temaDe(3)));

        assertThrows(AccesoDenegadoException.class, () -> temaService.updateTema(10L,
                new TemaRequest("Titulo ajeno", "Contenido", 1L), token(4, "diego", "USUARIO")));
        verify(temaRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("No se edita un tema moviendolo a una categoria inexistente")
    void noSeEditaConCategoriaInexistente() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(temaDe(3)));
        when(categoriaRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> temaService.updateTema(10L,
                new TemaRequest("Titulo valido", "Contenido", 9L), token(3, "camila", "USUARIO")));
        verify(temaRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("El autor puede eliminar su propio tema")
    void elAutorEliminaSuTema() {
        Tema tema = temaDe(3);
        when(temaRepository.findById(10L)).thenReturn(Optional.of(tema));

        temaService.deleteTema(10L, token(3, "camila", "USUARIO"));

        verify(temaRepository).delete(tema);
    }

    @Test
    @DisplayName("No se elimina un tema inexistente")
    void noSeEliminaTemaInexistente() {
        when(temaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> temaService.deleteTema(99L, token(3, "camila", "USUARIO")));
        verify(temaRepository, never()).delete(any());
    }
}
