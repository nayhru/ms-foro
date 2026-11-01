package com.foro.publicaciones.service;

import com.foro.publicaciones.dto.TemaRequest;
import com.foro.publicaciones.dto.TemaResponse;
import com.foro.publicaciones.exception.AccesoDenegadoException;
import com.foro.publicaciones.exception.RecursoNoEncontradoException;
import com.foro.publicaciones.model.Categoria;
import com.foro.publicaciones.model.Tema;
import com.foro.publicaciones.repository.CategoriaRepository;
import com.foro.publicaciones.repository.TemaRepository;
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
    void noPublicaEnCategoriaInexistente() {
        when(categoriaRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> temaService.createTema(new TemaRequest("Titulo", "Contenido", 9L), token(3, "camila", "USUARIO")));
    }

    @Test
    void unUsuarioNoEliminaTemasAjenos() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(temaDe(3)));

        assertThrows(AccesoDenegadoException.class, () -> temaService.deleteTema(10L, token(4, "diego", "USUARIO")));
        verify(temaRepository, never()).delete(any());
    }

    @Test
    void unModeradorPuedeEliminarTemasAjenos() {
        when(temaRepository.findById(10L)).thenReturn(Optional.of(temaDe(3)));

        assertDoesNotThrow(() -> temaService.deleteTema(10L, token(2, "moderador", "MODERADOR")));
        verify(temaRepository).delete(any(Tema.class));
    }

    @Test
    void laBusquedaConvierteFiltrosVaciosEnNulos() {
        when(temaRepository.buscar(null, null, "java")).thenReturn(List.of());

        temaService.buscarTemas(null, "  ", " java ");

        verify(temaRepository).buscar(null, null, "java");
    }
}
