package com.foro.publicaciones.service;

import com.foro.publicaciones.dto.CategoriaRequest;
import com.foro.publicaciones.exception.ConflictoException;
import com.foro.publicaciones.exception.RecursoNoEncontradoException;
import com.foro.publicaciones.model.Categoria;
import com.foro.publicaciones.repository.CategoriaRepository;
import com.foro.publicaciones.repository.TemaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Reglas de negocio de categorias")
class CategoriaServiceImplTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private TemaRepository temaRepository;

    @InjectMocks
    private CategoriaServiceImpl categoriaService;

    private static Categoria categoria(long id, String nombre) {
        Categoria categoria = new Categoria();
        categoria.setId(id);
        categoria.setNombre(nombre);
        return categoria;
    }

    private static CategoriaRequest datos(String nombre) {
        return new CategoriaRequest(nombre, "Descripcion de prueba", "bi-cpu");
    }

    @Test
    @DisplayName("Lista todas las categorias que entrega el repositorio")
    void listaTodasLasCategorias() {
        List<Categoria> categorias = List.of(categoria(1, "Tecnologia"), categoria(2, "Deportes"));
        when(categoriaRepository.findAll()).thenReturn(categorias);

        assertEquals(categorias, categoriaService.getAllCategorias());
    }

    @Test
    @DisplayName("Devuelve la categoria cuando el id existe")
    void devuelveCategoriaExistente() {
        Categoria tecnologia = categoria(1, "Tecnologia");
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(tecnologia));

        assertSame(tecnologia, categoriaService.getCategoriaById(1L));
    }

    @Test
    @DisplayName("Lanza no encontrado cuando la categoria no existe")
    void lanzaNoEncontradoSiNoExiste() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        RecursoNoEncontradoException error = assertThrows(RecursoNoEncontradoException.class,
                () -> categoriaService.getCategoriaById(99L));
        assertEquals("No existe la categoria con id 99", error.getMessage());
    }

    @Test
    @DisplayName("Crea la categoria copiando nombre, descripcion e icono")
    void creaCategoriaConTodosLosDatos() {
        when(categoriaRepository.existsByNombreIgnoreCase("Tecnologia")).thenReturn(false);
        when(categoriaRepository.save(any(Categoria.class))).thenAnswer(llamada -> {
            Categoria guardada = llamada.getArgument(0);
            guardada.setId(5L);
            return guardada;
        });

        Categoria creada = categoriaService.createCategoria(datos("Tecnologia"));

        assertEquals(5L, creada.getId());
        assertEquals("Tecnologia", creada.getNombre());
        assertEquals("Descripcion de prueba", creada.getDescripcion());
        assertEquals("bi-cpu", creada.getIcono());
    }

    @Test
    @DisplayName("No crea una categoria con un nombre repetido")
    void noCreaCategoriaRepetida() {
        when(categoriaRepository.existsByNombreIgnoreCase("Tecnologia")).thenReturn(true);

        ConflictoException error = assertThrows(ConflictoException.class,
                () -> categoriaService.createCategoria(datos("Tecnologia")));
        assertEquals("Ya existe la categoria Tecnologia", error.getMessage());
        verify(categoriaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Actualiza los datos de una categoria existente")
    void actualizaCategoriaExistente() {
        Categoria existente = categoria(1, "Tecnologia");
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(categoriaRepository.existsByNombreIgnoreCaseAndIdNot("Ciencia", 1L)).thenReturn(false);

        Categoria actualizada = categoriaService.updateCategoria(1L, datos("Ciencia"));

        assertSame(existente, actualizada);
        assertEquals("Ciencia", actualizada.getNombre());
        assertEquals("bi-cpu", actualizada.getIcono());
    }

    @Test
    @DisplayName("No actualiza si el nuevo nombre ya lo usa otra categoria")
    void noActualizaConNombreDeOtraCategoria() {
        Categoria existente = categoria(1, "Tecnologia");
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(categoriaRepository.existsByNombreIgnoreCaseAndIdNot("Deportes", 1L)).thenReturn(true);

        assertThrows(ConflictoException.class, () -> categoriaService.updateCategoria(1L, datos("Deportes")));
        assertEquals("Tecnologia", existente.getNombre());
    }

    @Test
    @DisplayName("No actualiza una categoria inexistente")
    void noActualizaCategoriaInexistente() {
        when(categoriaRepository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> categoriaService.updateCategoria(7L, datos("Ciencia")));
    }

    @Test
    @DisplayName("Elimina una categoria sin temas publicados")
    void eliminaCategoriaSinTemas() {
        Categoria existente = categoria(1, "Tecnologia");
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(temaRepository.existsByCategoriaId(1L)).thenReturn(false);

        categoriaService.deleteCategoria(1L);

        ArgumentCaptor<Categoria> eliminada = ArgumentCaptor.forClass(Categoria.class);
        verify(categoriaRepository).delete(eliminada.capture());
        assertSame(existente, eliminada.getValue());
    }

    @Test
    @DisplayName("No elimina una categoria que tiene temas publicados")
    void noEliminaCategoriaConTemas() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria(1, "Tecnologia")));
        when(temaRepository.existsByCategoriaId(1L)).thenReturn(true);

        ConflictoException error = assertThrows(ConflictoException.class, () -> categoriaService.deleteCategoria(1L));
        assertTrue(error.getMessage().contains("Tecnologia"));
        verify(categoriaRepository, never()).delete(any());
    }

    @Test
    @DisplayName("No elimina una categoria inexistente")
    void noEliminaCategoriaInexistente() {
        when(categoriaRepository.findById(8L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> categoriaService.deleteCategoria(8L));
        verify(categoriaRepository, never()).delete(any());
    }
}
