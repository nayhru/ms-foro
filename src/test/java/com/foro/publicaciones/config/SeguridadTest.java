package com.foro.publicaciones.config;

import com.foro.publicaciones.controller.CategoriaController;
import com.foro.publicaciones.controller.TemaController;
import com.foro.publicaciones.dto.CategoriaRequest;
import com.foro.publicaciones.dto.TemaRequest;
import com.foro.publicaciones.dto.TemaResponse;
import com.foro.publicaciones.exception.GlobalExceptionHandler;
import com.foro.publicaciones.model.Categoria;
import com.foro.publicaciones.service.CategoriaService;
import com.foro.publicaciones.service.ComentarioService;
import com.foro.publicaciones.service.TemaService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba la cadena de seguridad real (SecurityConfig + JwtConfig) sobre los controladores,
 * con servicios simulados. Solo levanta la capa web: no hay base de datos ni archivo .env.
 */
@SpringJUnitWebConfig(SeguridadTest.ConfiguracionPrueba.class)
@TestPropertySource(properties = {
        "app.jwt.secreto=" + SeguridadTest.SECRETO,
        "app.cors.origenes=http://localhost:4200"
})
@DisplayName("Seguridad con JWT y CORS")
class SeguridadTest {

    // Clave solo para pruebas, distinta de la que usa la aplicacion
    static final String SECRETO = "clave-de-prueba-para-tokens-hs256-de-32-bytes-o-mas";

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, JwtConfig.class, TemaController.class, CategoriaController.class,
            GlobalExceptionHandler.class})
    static class ConfiguracionPrueba {

        @Bean
        TemaService temaService() {
            return Mockito.mock(TemaService.class);
        }

        @Bean
        ComentarioService comentarioService() {
            return Mockito.mock(ComentarioService.class);
        }

        @Bean
        CategoriaService categoriaService() {
            return Mockito.mock(CategoriaService.class);
        }
    }

    @Autowired
    private WebApplicationContext contexto;

    @Autowired
    private TemaService temaService;

    @Autowired
    private CategoriaService categoriaService;

    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        reset(temaService, categoriaService);
        mockMvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    private static String token(long uid, String nombre, String rol, String secreto) throws Exception {
        JWTClaimsSet datos = new JWTClaimsSet.Builder()
                .subject(nombre)
                .claim("uid", uid)
                .claim("rol", rol)
                .issueTime(new Date())
                .expirationTime(Date.from(Instant.now().plusSeconds(600)))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), datos);
        jwt.sign(new MACSigner(secreto.getBytes(StandardCharsets.UTF_8)));
        return "Bearer " + jwt.serialize();
    }

    private static String token(long uid, String nombre, String rol) throws Exception {
        return token(uid, nombre, rol, SECRETO);
    }

    private static final String TEMA_VALIDO =
            "{\"titulo\":\"Aprendiendo Spring\",\"contenido\":\"Contenido del tema\",\"categoriaId\":1}";

    @Test
    @DisplayName("Las consultas GET de temas son publicas")
    void lasConsultasSonPublicas() throws Exception {
        when(temaService.getTemasRecientes()).thenReturn(List.of());

        mockMvc.perform(get("/api/temas/recientes"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Publicar sin token responde 401 con un JSON de error")
    void publicarSinTokenResponde401() throws Exception {
        mockMvc.perform(post("/api/temas").contentType(MediaType.APPLICATION_JSON).content(TEMA_VALIDO))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.mensaje").value("Debes iniciar sesion con un token valido"))
                .andExpect(jsonPath("$.ruta").value("/api/temas"));
        verify(temaService, never()).createTema(any(), any());
    }

    @Test
    @DisplayName("Un token firmado con otra clave responde 401")
    void tokenConFirmaInvalidaResponde401() throws Exception {
        String falso = token(3, "camila", "USUARIO", "otra-clave-distinta-que-tambien-tiene-32-bytes");

        mockMvc.perform(post("/api/temas").header(HttpHeaders.AUTHORIZATION, falso)
                        .contentType(MediaType.APPLICATION_JSON).content(TEMA_VALIDO))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Con un token valido se publica y el servicio recibe los datos del token")
    void conTokenValidoSePublica() throws Exception {
        when(temaService.createTema(any(TemaRequest.class), any(Jwt.class))).thenReturn(new TemaResponse(
                1L, "Aprendiendo Spring", "Contenido del tema", 1L, "Tecnologia", 3L, "camila", null, null, List.of()));

        mockMvc.perform(post("/api/temas").header(HttpHeaders.AUTHORIZATION, token(3, "camila", "USUARIO"))
                        .contentType(MediaType.APPLICATION_JSON).content(TEMA_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.autor").value("camila"));
        verify(temaService).createTema(any(TemaRequest.class),
                argThat(jwt -> "camila".equals(jwt.getSubject()) && "USUARIO".equals(jwt.getClaimAsString("rol"))));
    }

    @Test
    @DisplayName("Un USUARIO no puede crear categorias: responde 403 con un JSON de error")
    void unUsuarioNoCreaCategorias() throws Exception {
        mockMvc.perform(post("/api/categorias").header(HttpHeaders.AUTHORIZATION, token(3, "camila", "USUARIO"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Ciencia\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.estado").value(403))
                .andExpect(jsonPath("$.mensaje").value("Tu rol no tiene permiso para esta operacion"));
        verify(categoriaService, never()).createCategoria(any());
    }

    @Test
    @DisplayName("Un ADMIN si puede crear categorias")
    void unAdminCreaCategorias() throws Exception {
        Categoria creada = new Categoria();
        creada.setId(3L);
        creada.setNombre("Ciencia");
        when(categoriaService.createCategoria(any(CategoriaRequest.class))).thenReturn(creada);

        mockMvc.perform(post("/api/categorias").header(HttpHeaders.AUTHORIZATION, token(1, "admin", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Ciencia\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Ciencia"));
    }

    @Test
    @DisplayName("CORS permite el origen configurado")
    void corsPermiteOrigenConfigurado() throws Exception {
        mockMvc.perform(options("/api/temas")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
    }

    @Test
    @DisplayName("CORS rechaza un origen no autorizado")
    void corsRechazaOrigenNoAutorizado() throws Exception {
        mockMvc.perform(options("/api/temas")
                        .header(HttpHeaders.ORIGIN, "http://sitio-malicioso.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }
}
