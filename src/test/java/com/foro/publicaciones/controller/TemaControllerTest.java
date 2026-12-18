package com.foro.publicaciones.controller;

import com.foro.publicaciones.dto.ComentarioResponse;
import com.foro.publicaciones.dto.TemaDetalleResponse;
import com.foro.publicaciones.dto.TemaRequest;
import com.foro.publicaciones.dto.TemaResponse;
import com.foro.publicaciones.exception.GlobalExceptionHandler;
import com.foro.publicaciones.exception.RecursoNoEncontradoException;
import com.foro.publicaciones.service.ComentarioService;
import com.foro.publicaciones.service.TemaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
@DisplayName("API REST de temas")
class TemaControllerTest {

    @Mock
    private TemaService temaService;

    @Mock
    private ComentarioService comentarioService;

    @InjectMocks
    private TemaController temaController;

    private MockMvc mockMvc;

    private final Jwt usuario = Jwt.withTokenValue("token").header("alg", "HS256")
            .subject("camila").claim("uid", 3L).claim("rol", "USUARIO").build();

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.standaloneSetup(temaController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(usuario));
    }

    @AfterEach
    void limpiarSesion() {
        SecurityContextHolder.clearContext();
    }

    private static TemaResponse tema(long id, String titulo, List<Long> lena) {
        return new TemaResponse(id, titulo, "Contenido del tema", 1L, "Tecnologia", 3L, "camila",
                LocalDateTime.of(2026, 12, 1, 9, 0), null, lena);
    }

    private static final String TEMA_VALIDO =
            "{\"titulo\":\"Aprendiendo Spring\",\"contenido\":\"Contenido del tema\",\"categoriaId\":1}";

    @Test
    @DisplayName("GET /api/temas responde 200 y pasa los filtros al servicio")
    void buscaTemasConFiltros() throws Exception {
        when(temaService.buscarTemas(1L, "camila", "spring")).thenReturn(List.of(tema(1, "Aprendiendo Spring", List.of())));

        mockMvc.perform(get("/api/temas").param("categoriaId", "1").param("autor", "camila").param("texto", "spring"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].titulo").value("Aprendiendo Spring"))
                .andExpect(jsonPath("$[0].categoria").value("Tecnologia"));
    }

    @Test
    @DisplayName("GET /api/temas sin filtros envia nulos al servicio")
    void buscaTemasSinFiltros() throws Exception {
        when(temaService.buscarTemas(null, null, null)).thenReturn(List.of());

        mockMvc.perform(get("/api/temas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("GET /api/temas/recientes responde 200 con los ultimos temas")
    void listaTemasRecientes() throws Exception {
        when(temaService.getTemasRecientes()).thenReturn(List.of(tema(2, "Nuevo", List.of()), tema(1, "Viejo", List.of())));

        mockMvc.perform(get("/api/temas/recientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(2));
    }

    @Test
    @DisplayName("GET /api/temas/{id} responde 200 con el detalle y sus comentarios")
    void obtieneDetalleDeTema() throws Exception {
        ComentarioResponse comentario = new ComentarioResponse(7L, 1L, "Buen tema", 4L, "diego", null, null);
        when(temaService.getTemaById(1L))
                .thenReturn(new TemaDetalleResponse(tema(1, "Aprendiendo Spring", List.of()), 1, List.of(comentario)));

        mockMvc.perform(get("/api/temas/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tema.id").value(1))
                .andExpect(jsonPath("$.totalComentarios").value(1))
                .andExpect(jsonPath("$.comentarios[0].autor").value("diego"));
    }

    @Test
    @DisplayName("GET /api/temas/{id} responde 404 si el tema no existe")
    void temaInexistenteResponde404() throws Exception {
        when(temaService.getTemaById(99L)).thenThrow(new RecursoNoEncontradoException("No existe el tema con id 99"));

        mockMvc.perform(get("/api/temas/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    @DisplayName("GET /api/temas/{id}/comentarios responde 200 con los comentarios del tema")
    void listaComentariosDelTema() throws Exception {
        when(comentarioService.getComentariosPorTema(1L))
                .thenReturn(List.of(new ComentarioResponse(7L, 1L, "Buen tema", 4L, "diego", null, null)));

        mockMvc.perform(get("/api/temas/1/comentarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].contenido").value("Buen tema"));
    }

    @Test
    @DisplayName("POST /api/temas responde 201 y usa el usuario del token")
    void creaTema() throws Exception {
        when(temaService.createTema(any(TemaRequest.class), eq(usuario))).thenReturn(tema(1, "Aprendiendo Spring", List.of()));

        mockMvc.perform(post("/api/temas").contentType(MediaType.APPLICATION_JSON).content(TEMA_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.autor").value("camila"));
        verify(temaService).createTema(new TemaRequest("Aprendiendo Spring", "Contenido del tema", 1L), usuario);
    }

    @Test
    @DisplayName("POST /api/temas responde 400 si el titulo es muy corto y falta la categoria")
    void rechazaTemaInvalido() throws Exception {
        mockMvc.perform(post("/api/temas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Hola\",\"contenido\":\"Contenido\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.titulo").value("El titulo debe tener entre 5 y 150 caracteres"))
                .andExpect(jsonPath("$.detalles.categoriaId").value("La categoria es obligatoria"));
        verify(temaService, never()).createTema(any(), any());
    }

    @Test
    @DisplayName("PUT /api/temas/{id} responde 200 con el tema editado")
    void editaTema() throws Exception {
        when(temaService.updateTema(eq(1L), any(TemaRequest.class), eq(usuario))).thenReturn(tema(1, "Aprendiendo Spring", List.of()));

        mockMvc.perform(put("/api/temas/1").contentType(MediaType.APPLICATION_JSON).content(TEMA_VALIDO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("POST /api/temas/{id}/lena responde 200 con la lena actualizada")
    void echaLena() throws Exception {
        when(temaService.echarLena(1L, usuario)).thenReturn(tema(1, "Aprendiendo Spring", List.of(3L)));

        mockMvc.perform(post("/api/temas/1/lena"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lena[0]").value(3));
    }

    @Test
    @DisplayName("DELETE /api/temas/{id}/lena responde 200 sin la lena del usuario")
    void quitaLena() throws Exception {
        when(temaService.quitarLena(1L, usuario)).thenReturn(tema(1, "Aprendiendo Spring", List.of()));

        mockMvc.perform(delete("/api/temas/1/lena"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lena", hasSize(0)));
    }

    @Test
    @DisplayName("DELETE /api/temas/{id} responde 204")
    void eliminaTema() throws Exception {
        mockMvc.perform(delete("/api/temas/1"))
                .andExpect(status().isNoContent());
        verify(temaService).deleteTema(1L, usuario);
    }
}
