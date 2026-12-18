package com.foro.publicaciones.exception;

import com.foro.publicaciones.dto.ErrorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.sql.SQLException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Manejador global de errores")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler manejador = new GlobalExceptionHandler();

    private MockHttpServletRequest request;

    @BeforeEach
    void configurar() {
        request = new MockHttpServletRequest("POST", "/api/temas");
    }

    private static void verificar(ResponseEntity<ErrorResponse> respuesta, HttpStatus estado, String mensaje) {
        assertEquals(estado, respuesta.getStatusCode());
        ErrorResponse cuerpo = respuesta.getBody();
        assertNotNull(cuerpo);
        assertEquals(estado.value(), cuerpo.estado());
        assertEquals(estado.getReasonPhrase(), cuerpo.error());
        assertEquals(mensaje, cuerpo.mensaje());
        assertEquals("/api/temas", cuerpo.ruta());
        assertNotNull(cuerpo.fecha());
    }

    @Test
    @DisplayName("Los errores de validacion responden 400 con el primer mensaje de cada campo")
    void validacionDevuelveDetallesPorCampo() {
        BeanPropertyBindingResult errores = new BeanPropertyBindingResult(new Object(), "tema");
        errores.addError(new FieldError("tema", "titulo", "El titulo es obligatorio"));
        errores.addError(new FieldError("tema", "titulo", "El titulo debe tener entre 5 y 150 caracteres"));
        errores.addError(new FieldError("tema", "categoriaId", "La categoria es obligatoria"));
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        when(ex.getBindingResult()).thenReturn(errores);

        ResponseEntity<ErrorResponse> respuesta = manejador.validacion(ex, request);

        verificar(respuesta, HttpStatus.BAD_REQUEST, "Los datos enviados no son validos");
        assertEquals(Map.of("titulo", "El titulo es obligatorio", "categoriaId", "La categoria es obligatoria"),
                respuesta.getBody().detalles());
    }

    @Test
    @DisplayName("Recurso no encontrado responde 404 con el mensaje de la excepcion")
    void noEncontradoResponde404() {
        ResponseEntity<ErrorResponse> respuesta =
                manejador.noEncontrado(new RecursoNoEncontradoException("No existe el tema con id 5"), request);

        verificar(respuesta, HttpStatus.NOT_FOUND, "No existe el tema con id 5");
        assertNull(respuesta.getBody().detalles());
    }

    @Test
    @DisplayName("Un conflicto responde 409")
    void conflictoResponde409() {
        verificar(manejador.conflicto(new ConflictoException("Ya existe"), request), HttpStatus.CONFLICT, "Ya existe");
    }

    @Test
    @DisplayName("Un acceso denegado responde 403")
    void accesoDenegadoResponde403() {
        verificar(manejador.accesoDenegado(new AccesoDenegadoException("Sin permiso"), request),
                HttpStatus.FORBIDDEN, "Sin permiso");
    }

    @Test
    @DisplayName("Un JSON ilegible responde 400")
    void jsonInvalidoResponde400() {
        verificar(manejador.jsonInvalido(mock(HttpMessageNotReadableException.class), request),
                HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud no es un JSON valido");
    }

    @Test
    @DisplayName("Un parametro de tipo incorrecto responde 400 indicando valor y parametro")
    void tipoInvalidoResponde400() {
        MethodArgumentTypeMismatchException ex = mock(MethodArgumentTypeMismatchException.class);
        when(ex.getValue()).thenReturn("abc");
        when(ex.getName()).thenReturn("id");

        verificar(manejador.tipoInvalido(ex, request), HttpStatus.BAD_REQUEST,
                "El valor 'abc' no es valido para el parametro id");
    }

    @Test
    @DisplayName("Una ruta inexistente responde 404")
    void rutaInexistenteResponde404() {
        verificar(manejador.rutaInexistente(mock(NoResourceFoundException.class), request),
                HttpStatus.NOT_FOUND, "La ruta solicitada no existe");
    }

    @Test
    @DisplayName("Un metodo HTTP no soportado responde 405")
    void metodoNoPermitidoResponde405() {
        verificar(manejador.metodoNoPermitido(new HttpRequestMethodNotSupportedException("PATCH"), request),
                HttpStatus.METHOD_NOT_ALLOWED, "El metodo PATCH no esta permitido en esta ruta");
    }

    @Test
    @DisplayName("Una restriccion de base de datos responde 409 sin exponer el error SQL")
    void integridadResponde409() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException("fallo",
                new SQLException("ORA-00001: restriccion unica violada"));

        verificar(manejador.integridad(ex, request), HttpStatus.CONFLICT,
                "La operacion viola una restriccion de la base de datos");
    }

    @Test
    @DisplayName("Cualquier otro error responde 500 con un mensaje generico")
    void errorGeneralResponde500() {
        verificar(manejador.general(new IllegalStateException("detalle interno"), request),
                HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrio un error interno en el servidor");
    }
}
