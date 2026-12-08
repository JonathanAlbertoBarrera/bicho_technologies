package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.common;

import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ApiResponse> status(ResponseStatusException e) {
        var status = HttpStatus.valueOf(e.getStatusCode().value());
        return failure(status, e.getReason() == null ? status.getReasonPhrase() : e.getReason());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiResponse> invalid(Exception e) {
        return failure(HttpStatus.BAD_REQUEST, "Revisa los datos enviados.");
    }

    @ExceptionHandler({DataIntegrityViolationException.class, org.hibernate.exception.ConstraintViolationException.class})
    ResponseEntity<ApiResponse> conflict(RuntimeException error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException violation) {
                if ("empresa_nombre_unico_idx".equals(violation.getConstraintName()))
                    return failure(HttpStatus.CONFLICT, "Ya existe una empresa con ese nombre.");
                if ("empresa_sucursal_nombre_idx".equals(violation.getConstraintName()))
                    return failure(HttpStatus.CONFLICT, "Ya existe una sucursal con ese nombre en la empresa.");
                if ("ux_catalogo_sistema_nombre".equals(violation.getConstraintName()))
                    return failure(HttpStatus.CONFLICT, "Ya existe un registro con ese nombre en el catálogo.");
                if ("catalogo_nombre_unico_idx".equals(violation.getConstraintName()))
                    return failure(HttpStatus.CONFLICT, "Ya existe un producto o servicio con ese nombre.");
            }
        }
        return failure(HttpStatus.CONFLICT, "El registro ya existe o está en uso.");
    }

    @ExceptionHandler(org.springframework.dao.OptimisticLockingFailureException.class)
    ResponseEntity<ApiResponse> concurrentUpdate() {
        return failure(HttpStatus.CONFLICT, "El registro cambió durante la operación. Vuelve a consultarlo.");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiResponse> unexpected(Exception e) {
        if (e instanceof org.springframework.web.ErrorResponse expected) {
            var status = HttpStatus.valueOf(expected.getStatusCode().value());
            return failure(status, status.getReasonPhrase());
        }
        LoggerFactory.getLogger(getClass()).error("Error interno ({})", e.getClass().getSimpleName());
        return failure(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error interno.");
    }

    private ResponseEntity<ApiResponse> failure(HttpStatus status, String detail) {
        return ResponseEntity.status(status).body(ApiResponse.failure(status, detail));
    }
}
