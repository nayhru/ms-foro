package com.foro.publicaciones.service;

import com.foro.publicaciones.exception.AccesoDenegadoException;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Set;

// Reglas compartidas: el autor, un MODERADOR o un ADMIN pueden editar o eliminar contenido
final class Permisos {

    private static final Set<String> ROLES_DE_GESTION = Set.of("ADMIN", "MODERADOR");

    private Permisos() {
    }

    static Long idUsuario(Jwt usuario) {
        return ((Number) usuario.getClaim("uid")).longValue();
    }

    static void validarAutorOGestor(Long idAutor, Jwt usuario) {
        boolean esAutor = idAutor.equals(idUsuario(usuario));
        String rol = usuario.getClaimAsString("rol");
        // Set.of no acepta null: un token sin rol se trata como un usuario sin permisos de gestión
        if (!esAutor && (rol == null || !ROLES_DE_GESTION.contains(rol))) {
            throw new AccesoDenegadoException("Solo el autor, un MODERADOR o un ADMIN pueden realizar esta accion");
        }
    }
}
