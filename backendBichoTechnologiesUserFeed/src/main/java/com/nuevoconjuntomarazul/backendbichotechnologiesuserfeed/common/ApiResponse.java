package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.common;

import org.springframework.http.HttpStatus;

public record ApiResponse(int statusCode, String status, String message, boolean error, String errorMessage, Object data) {
    public static ApiResponse success(HttpStatus status, String message, Object data) {
        return new ApiResponse(status.value(), status.name(), message, false, null, data);
    }
    public static ApiResponse failure(HttpStatus status, String detail) {
        return new ApiResponse(status.value(), status.name(), "No se completó la solicitud", true, detail, null);
    }
}
