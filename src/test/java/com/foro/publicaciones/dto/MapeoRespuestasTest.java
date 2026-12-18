package com.foro.publicaciones.dto;

import com.foro.publicaciones.model.Categoria;
import com.foro.publicaciones.model.Comentario;
import com.foro.publicaciones.model.Tema;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Mapeo de entidades a respuestas")
class MapeoRespuestasTest {

    private static final LocalDateTime CREACION = LocalDateTime.of(2026, 12, 1, 9, 0);
    private static final LocalDateTime EDICION = LocalDateTime.of(2026, 12, 2, 18, 15);

    private static Tema tema() {
        Categoria categoria = new Categoria();
        categoria.setId(1L);
        categoria.setNombre("Tecnologia");
        Tema tema = new Tema();
        tema.setId(10L);
        tema.setTitulo("Aprendiendo Spring");
        tema.setContenido("Contenido del tema");
        tema.setCategoria(categoria);
        tema.setUsuarioId(3L);
        tema.setAutor("camila");
        tema.setFechaCreacion(CREACION);
        tema.setFechaActualizacion(EDICION);
        return tema;
    }

    private static Comentario comentario(Tema tema, long id, String contenido) {
        Comentario comentario = new Comentario();
        comentario.setId(id);
        comentario.setTema(tema);
        comentario.setContenido(contenido);
        comentario.setUsuarioId(4L);
        comentario.setAutor("diego");
        comentario.setFechaCreacion(CREACION);
        return comentario;
    }

    @Test
    @DisplayName("TemaResponse copia todos los campos y ordena la lena de menor a mayor")
    void temaResponseCopiaCamposYOrdenaLena() {
        Tema tema = tema();
        tema.getLena().addAll(List.of(9L, 2L, 5L));

        TemaResponse respuesta = TemaResponse.desde(tema);

        assertEquals(10L, respuesta.id());
        assertEquals("Aprendiendo Spring", respuesta.titulo());
        assertEquals("Contenido del tema", respuesta.contenido());
        assertEquals(1L, respuesta.categoriaId());
        assertEquals("Tecnologia", respuesta.categoria());
        assertEquals(3L, respuesta.usuarioId());
        assertEquals("camila", respuesta.autor());
        assertEquals(CREACION, respuesta.fechaCreacion());
        assertEquals(EDICION, respuesta.fechaActualizacion());
        assertEquals(List.of(2L, 5L, 9L), respuesta.lena());
    }

    @Test
    @DisplayName("ComentarioResponse toma el id del tema al que pertenece")
    void comentarioResponseTomaIdDelTema() {
        ComentarioResponse respuesta = ComentarioResponse.desde(comentario(tema(), 20L, "Buen aporte"));

        assertEquals(20L, respuesta.id());
        assertEquals(10L, respuesta.temaId());
        assertEquals("Buen aporte", respuesta.contenido());
        assertEquals(4L, respuesta.usuarioId());
        assertEquals("diego", respuesta.autor());
        assertEquals(CREACION, respuesta.fechaCreacion());
    }

    @Test
    @DisplayName("TemaDetalleResponse incluye el tema, el total y la lista de comentarios")
    void temaDetalleIncluyeComentarios() {
        Tema tema = tema();
        tema.getComentarios().add(comentario(tema, 20L, "Primero"));
        tema.getComentarios().add(comentario(tema, 21L, "Segundo"));

        TemaDetalleResponse detalle = TemaDetalleResponse.desde(tema);

        assertEquals(10L, detalle.tema().id());
        assertEquals(2, detalle.totalComentarios());
        assertEquals("Segundo", detalle.comentarios().get(1).contenido());
    }

    @Test
    @DisplayName("TemaDetalleResponse de un tema sin comentarios tiene total cero")
    void temaDetalleSinComentarios() {
        TemaDetalleResponse detalle = TemaDetalleResponse.desde(tema());

        assertEquals(0, detalle.totalComentarios());
        assertTrue(detalle.comentarios().isEmpty());
    }

    @Test
    @DisplayName("ErrorResponse registra la fecha actual y conserva los datos del error")
    void errorResponseRegistraFecha() {
        LocalDateTime antes = LocalDateTime.now();

        ErrorResponse error = ErrorResponse.de(400, "Bad Request", "Datos invalidos", "/api/temas",
                Map.of("titulo", "El titulo es obligatorio"));

        assertNotNull(error.fecha());
        assertTrue(!error.fecha().isBefore(antes));
        assertEquals(400, error.estado());
        assertEquals("Bad Request", error.error());
        assertEquals("Datos invalidos", error.mensaje());
        assertEquals("/api/temas", error.ruta());
        assertEquals("El titulo es obligatorio", error.detalles().get("titulo"));
    }
}
