package com.GovTrack.app.exception;

import com.GovTrack.app.dto.ErrorRespuestaDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ManejadorExcepciones {

    private static final Logger log =
            LoggerFactory.getLogger(ManejadorExcepciones.class);

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorRespuestaDTO> manejarNoEncontrado(
            RecursoNoEncontradoException exception) {

        return responder(HttpStatus.NOT_FOUND, exception.getMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorRespuestaDTO> manejarValidacion(
            MethodArgumentNotValidException exception) {

        Map<String, String> errores = new LinkedHashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error -> errores.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage()
                ));

        String mensaje = errores.isEmpty()
                ? "Los datos enviados no son válidos"
                : errores.values().iterator().next();

        return responder(HttpStatus.BAD_REQUEST, mensaje, errores);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorRespuestaDTO> manejarValidacionDeParametros(
            HandlerMethodValidationException exception) {

        return responder(
                HttpStatus.BAD_REQUEST,
                "Los datos enviados no son válidos",
                null
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorRespuestaDTO> manejarCuerpoInvalido(
            HttpMessageNotReadableException exception) {

        return responder(
                HttpStatus.BAD_REQUEST,
                "El cuerpo de la solicitud no tiene un formato válido",
                null
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorRespuestaDTO> manejarTipoInvalido(
            MethodArgumentTypeMismatchException exception) {

        return responder(
                HttpStatus.BAD_REQUEST,
                "El parámetro " + exception.getName() + " no tiene un formato válido",
                null
        );
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorRespuestaDTO> manejarEstado(
            ResponseStatusException exception) {

        HttpStatus estado = resolverEstado(exception.getStatusCode().value());

        String mensaje = exception.getReason() != null
                ? exception.getReason()
                : mensajeGenerico(estado);

        return responder(estado, mensaje, null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorRespuestaDTO> manejarAccesoDenegado(
            AccessDeniedException exception) {

        String mensaje = exception instanceof AuthorizationDeniedException
                || exception.getMessage() == null
                ? "No tienes permisos para realizar esta operación"
                : exception.getMessage();

        return responder(HttpStatus.FORBIDDEN, mensaje, null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorRespuestaDTO> manejarConflictoDeDatos(
            DataIntegrityViolationException exception) {

        return responder(
                HttpStatus.CONFLICT,
                "La operación entra en conflicto con datos existentes",
                null
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorRespuestaDTO> manejarGeneral(
            Exception exception) {

        if (exception instanceof ErrorResponse error) {
            HttpStatus estado = resolverEstado(error.getStatusCode().value());

            return responder(estado, mensajeGenerico(estado), null);
        }

        log.error("Error no controlado al procesar la solicitud", exception);

        return responder(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno. Intenta nuevamente más tarde",
                null
        );
    }

    private HttpStatus resolverEstado(int codigo) {
        HttpStatus estado = HttpStatus.resolve(codigo);

        return estado != null ? estado : HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private String mensajeGenerico(HttpStatus estado) {
        return switch (estado) {
            case BAD_REQUEST -> "La solicitud no es válida";
            case NOT_FOUND -> "El recurso solicitado no existe";
            case METHOD_NOT_ALLOWED -> "El método HTTP no está permitido para este recurso";
            case UNSUPPORTED_MEDIA_TYPE -> "El tipo de contenido no es compatible";
            case CONFLICT -> "La operación entra en conflicto con el estado actual";
            default -> estado.getReasonPhrase();
        };
    }

    private ResponseEntity<ErrorRespuestaDTO> responder(
            HttpStatus estado,
            String mensaje,
            Map<String, String> errores) {

        return ResponseEntity.status(estado)
                .body(new ErrorRespuestaDTO(estado.value(), mensaje, errores));
    }
}