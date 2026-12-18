package com.foro.publicaciones.controller;

import com.foro.publicaciones.dto.CategoriaRequest;
import com.foro.publicaciones.exception.ConflictoException;
import com.foro.publicaciones.exception.GlobalExceptionHandler;
import com.foro.publicaciones.exception.RecursoNoEncontradoException;
import com.foro.publicaciones.model.Categoria;
import com.foro.publicaciones.service.CategoriaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("API REST de categorias")
class CategoriaControllerTest {

    @Mock
    private CategoriaService categoriaService;

    @InjectMocks
    private CategoriaController categoriaController;

    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.standaloneSetup(categoriaController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static Categoria categoria(long id, String nombre) {
        Categoria categoria = new Categoria();
        categoria.setId(id);
        categoria.setNombre(nombre);
        categoria.setIcono("bi-cpu");
        return categoria;
    }

    @Test
    @DisplayName("GET /api/categorias responde 200 con la lista")
    void listaCategorias() throws Exception {
        when(categoriaService.getAllCategorias()).thenReturn(List.of(categoria(1, "Tecnologia"), categoria(2, "Deportes")));

        mockMvc.perform(get("/api/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].nombre").value("Tecnologia"));
    }

    @Test
    @DisplayName("GET /api/categorias/{id} responde 200 con la categoria")
    void obtieneCategoriaPorId() throws Exception {
        when(categoriaService.getCategoriaById(1L)).thenReturn(categoria(1, "Tecnologia"));

        mockMvc.perform(get("/api/categorias/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.icono").value("bi-cpu"));
    }

    @Test
    @DisplayName("GET /api/categorias/{id} responde 404 si no existe")
    void respondeNoEncontrado() throws Exception {
        when(categoriaService.getCategoriaById(9L)).thenThrow(new RecursoNoEncontradoException("No existe la categoria con id 9"));

        mockMvc.perform(get("/api/categorias/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404))
                .andExpect(jsonPath("$.mensaje").value("No existe la categoria con id 9"))
                .andExpect(jsonPath("$.ruta").value("/api/categorias/9"));
    }

    @Test
    @DisplayName("GET /api/categorias/{id} responde 400 si el id no es numerico")
    void respondeSolicitudInvalidaConIdNoNumerico() throws Exception {
        mockMvc.perform(get("/api/categorias/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El valor 'abc' no es valido para el parametro id"));
    }

    @Test
    @DisplayName("POST /api/categorias responde 201 con la categoria creada")
    void creaCategoria() throws Exception {
        when(categoriaService.createCategoria(any(CategoriaRequest.class))).thenReturn(categoria(3, "Ciencia"));

        mockMvc.perform(post("/api/categorias").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ciencia\",\"descripcion\":\"Temas de ciencia\",\"icono\":\"bi-cpu\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.nombre").value("Ciencia"));
    }

    @Test
    @DisplayName("POST /api/categorias responde 400 con el detalle de los campos invalidos")
    void rechazaCategoriaInvalida() throws Exception {
        mockMvc.perform(post("/api/categorias").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\",\"icono\":\"icono-malo\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Los datos enviados no son validos"))
                .andExpect(jsonPath("$.detalles.nombre").value("El nombre de la categoria es obligatorio"))
                .andExpect(jsonPath("$.detalles.icono").exists());
        verify(categoriaService, never()).createCategoria(any());
    }

    @Test
    @DisplayName("POST /api/categorias responde 400 si el JSON esta mal formado")
    void rechazaJsonMalFormado() throws Exception {
        mockMvc.perform(post("/api/categorias").contentType(MediaType.APPLICATION_JSON).content("{nombre:"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El cuerpo de la solicitud no es un JSON valido"));
    }

    @Test
    @DisplayName("POST /api/categorias responde 409 si el nombre ya existe")
    void respondeConflictoSiNombreRepetido() throws Exception {
        when(categoriaService.createCategoria(any(CategoriaRequest.class)))
                .thenThrow(new ConflictoException("Ya existe la categoria Ciencia"));

        mockMvc.perform(post("/api/categorias").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ciencia\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.mensaje").value("Ya existe la categoria Ciencia"));
    }

    @Test
    @DisplayName("PUT /api/categorias/{id} responde 200 con la categoria actualizada")
    void actualizaCategoria() throws Exception {
        when(categoriaService.updateCategoria(any(), any(CategoriaRequest.class))).thenReturn(categoria(1, "Tecnologia y ciencia"));

        mockMvc.perform(put("/api/categorias/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Tecnologia y ciencia\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Tecnologia y ciencia"));
    }

    @Test
    @DisplayName("DELETE /api/categorias/{id} responde 204")
    void eliminaCategoria() throws Exception {
        mockMvc.perform(delete("/api/categorias/1"))
                .andExpect(status().isNoContent());
        verify(categoriaService).deleteCategoria(1L);
    }

    @Test
    @DisplayName("DELETE /api/categorias/{id} responde 409 si la categoria tiene temas")
    void noEliminaCategoriaConTemas() throws Exception {
        doThrow(new ConflictoException("No se puede eliminar la categoria Tecnologia porque tiene temas publicados"))
                .when(categoriaService).deleteCategoria(1L);

        mockMvc.perform(delete("/api/categorias/1"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Un metodo no soportado responde 405")
    void metodoNoPermitido() throws Exception {
        mockMvc.perform(put("/api/categorias").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.mensaje").value("El metodo PUT no esta permitido en esta ruta"));
    }
}
