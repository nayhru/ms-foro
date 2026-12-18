package com.foro.publicaciones.service;

import com.foro.publicaciones.exception.AccesoDenegadoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Reglas compartidas de permisos")
class PermisosTest {

    private static Jwt token(Object uid, String rol) {
        return Jwt.withTokenValue("token").header("alg", "HS256")
                .subject("usuario").claim("uid", uid).claim("rol", rol).build();
    }

    @Test
    @DisplayName("Lee el id del usuario aunque el claim venga como Integer")
    void leeIdDeUsuarioComoLong() {
        assertEquals(7L, Permisos.idUsuario(token(7, "USUARIO")));
        assertEquals(8L, Permisos.idUsuario(token(8L, "USUARIO")));
    }

    @Test
    @DisplayName("El autor siempre puede gestionar su contenido")
    void elAutorPuedeGestionar() {
        assertDoesNotThrow(() -> Permisos.validarAutorOGestor(3L, token(3L, "USUARIO")));
    }

    @ParameterizedTest(name = "El rol {0} puede gestionar contenido ajeno")
    @ValueSource(strings = {"ADMIN", "MODERADOR"})
    void losRolesDeGestionPuedenGestionarContenidoAjeno(String rol) {
        assertDoesNotThrow(() -> Permisos.validarAutorOGestor(3L, token(9L, rol)));
    }

    @Test
    @DisplayName("Un USUARIO no puede gestionar contenido ajeno")
    void unUsuarioNoGestionaContenidoAjeno() {
        assertThrows(AccesoDenegadoException.class, () -> Permisos.validarAutorOGestor(3L, token(9L, "USUARIO")));
    }

    @Test
    @DisplayName("Un token sin rol se rechaza con 403 y no con un error interno")
    void unTokenSinRolNoGestionaContenidoAjeno() {
        Jwt sinRol = Jwt.withTokenValue("token").header("alg", "HS256")
                .subject("usuario").claim("uid", 9L).build();
        assertThrows(AccesoDenegadoException.class, () -> Permisos.validarAutorOGestor(3L, sinRol));
    }
}
