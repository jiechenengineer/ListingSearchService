package com.example.mlssearch.api;

import jakarta.servlet.http.HttpServletRequest;
import com.example.mlssearch.service.InvalidSearchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

/** Converts expected request failures and unexpected errors into consistent JSON responses. */
@RestControllerAdvice
public class ApiExceptionHandler {
    /** Maps invalid filter values to HTTP 400. */
    @ExceptionHandler(InvalidSearchException.class)
    public ResponseEntity<ApiError> handleInvalidSearch(
            InvalidSearchException exception, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    /** Maps query parameters that cannot be converted to their declared types to HTTP 400. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception, HttpServletRequest request) {
        String message = "Parameter '%s' has an invalid value '%s'."
                .formatted(exception.getName(), exception.getValue());
        return error(HttpStatus.BAD_REQUEST, message, request);
    }

    /** Maps missing required query parameters to HTTP 400. */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingParameter(
            MissingServletRequestParameterException exception, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST,
                "Required parameter '%s' is missing.".formatted(exception.getParameterName()), request);
    }

    /** Maps malformed request bodies to HTTP 400. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(
            HttpMessageNotReadableException exception, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "Request body contains an invalid value or is malformed.", request);
    }

    /** Preserves the HTTP status and reason supplied by controller code. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> handleResponseStatus(
            ResponseStatusException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        String message = exception.getReason() == null ? status.getReasonPhrase() : exception.getReason();
        return error(status, message, request);
    }

    /** Hides internal exception details while returning a generic HTTP 500 response. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(
            Exception exception, HttpServletRequest request) {
        // Do not leak stack traces or internal exception details in the API response.
        return error(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected server error occurred.", request);
    }

    /** Creates a timestamped API error response for the given request path. */
    private ResponseEntity<ApiError> error(HttpStatus status, String message,
                                           HttpServletRequest request) {
        ApiError body = new ApiError(Instant.now(), status.value(), status.getReasonPhrase(),
                message, request.getRequestURI());
        return ResponseEntity.status(status).body(body);
    }
}
