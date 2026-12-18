package com.foro.publicaciones.controller;

import com.foro.publicaciones.dto.ComentarioRequest;
import com.foro.publicaciones.dto.ComentarioResponse;
import com.foro.publicaciones.dto.ComentarioUpdateRequest;
import com.foro.publicaciones.exception.AccesoDenegadoException;
import com.foro.publicaciones.exception.GlobalExceptionHandler;
import com.foro.publicaciones.service.ComentarioService;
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
@DisplayName("API REST de comentarios")
class ComentarioControllerTest {

    @Mock
    private ComentarioService comentarioService;

    @InjectMocks
    private ComentarioController comentarioController;

    private MockMvc mockMvc;

    private final Jwt usuario = Jwt.withTokenValue("token").header("alg", "HS256")
            .subject("camila").claim("uid", 3L).claim("rol", "USUARIO").build();

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.standaloneSetup(comentarioController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(usuario));
    }

    @AfterEach
    void limpiarSesion() {
        SecurityContextHolder.clearContext();
    }

    private static ComentarioResponse respuesta(long id, String contenido) {
        return new ComentarioResponse(id, 10L, contenido, 3L, "camila", LocalDateTime.of(2026, 12, 1, 10, 30), null);
    }

    @Test
    @DisplayName("GET /api/comentarios sin filtro responde 200 con todos")
    void listaTodosLosComentarios() throws Exception {
        when(comentarioService.getComentarios(null)).thenReturn(List.of(respuesta(1, "Hola"), respuesta(2, "Chao")));

        mockMvc.perform(get("/api/comentarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].contenido").value("Chao"));
    }

    @Test
    @DisplayName("GET /api/comentarios?usuarioId filtra por usuario")
    void filtraComentariosPorUsuario() throws Exception {
        when(comentarioService.getComentarios(3L)).thenReturn(List.of(respuesta(1, "Hola")));

        mockMvc.perform(get("/api/comentarios").param("usuarioId", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].usuarioId").value(3))
                .andExpect(jsonPath("$[0].autor").value("camila"));
    }

    @Test
    @DisplayName("GET /api/comentarios/{id} responde 200 con el comentario")
    void obtieneComentarioPorId() throws Exception {
        when(comentarioService.getComentarioById(1L)).thenReturn(respuesta(1, "Hola"));

        mockMvc.perform(get("/api/comentarios/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.temaId").value(10));
    }

    @Test
    @DisplayName("POST /api/comentarios responde 201 y usa el usuario del token")
    void creaComentario() throws Exception {
        when(comentarioService.createComentario(any(ComentarioRequest.class), eq(usuario))).thenReturn(respuesta(5, "Buen tema"));

        mockMvc.perform(post("/api/comentarios").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenido\":\"Buen tema\",\"temaId\":10}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
        verify(comentarioService).createComentario(new ComentarioRequest("Buen tema", 10L), usuario);
    }

    @Test
    @DisplayName("POST /api/comentarios responde 400 si falta el contenido o el tema")
    void rechazaComentarioInvalido() throws Exception {
        mockMvc.perform(post("/api/comentarios").contentType(MediaType.APPLICATION_JSON).content("{\"contenido\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.contenido").value("El contenido es obligatorio"))
                .andExpect(jsonPath("$.detalles.temaId").value("El tema es obligatorio"));
        verify(comentarioService, never()).createComentario(any(), any());
    }

    @Test
    @DisplayName("PUT /api/comentarios/{id} responde 200 con el comentario editado")
    void editaComentario() throws Exception {
        when(comentarioService.updateComentario(eq(1L), any(ComentarioUpdateRequest.class), eq(usuario)))
                .thenReturn(respuesta(1, "Editado"));

        mockMvc.perform(put("/api/comentarios/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenido\":\"Editado\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido").value("Editado"));
    }

    @Test
    @DisplayName("PUT /api/comentarios/{id} responde 403 si no es el autor")
    void noEditaComentarioAjeno() throws Exception {
        when(comentarioService.updateComentario(eq(1L), any(ComentarioUpdateRequest.class), eq(usuario)))
                .thenThrow(new AccesoDenegadoException("Solo el autor, un MODERADOR o un ADMIN pueden realizar esta accion"));

        mockMvc.perform(put("/api/comentarios/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenido\":\"Editado\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.estado").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    @DisplayName("DELETE /api/comentarios/{id} responde 204")
    void eliminaComentario() throws Exception {
        mockMvc.perform(delete("/api/comentarios/1"))
                .andExpect(status().isNoContent());
        verify(comentarioService).deleteComentario(1L, usuario);
    }

    @Test
    @DisplayName("Un error inesperado responde 500 sin exponer detalles internos")
    void errorInesperadoResponde500() throws Exception {
        doThrow(new IllegalStateException("detalle interno")).when(comentarioService).deleteComentario(1L, usuario);

        mockMvc.perform(delete("/api/comentarios/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje").value("Ocurrio un error interno en el servidor"));
    }
}
