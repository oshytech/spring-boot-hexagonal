package com.example.orders.infrastructure.adapter.in.rest;

import com.example.orders.domain.exception.CurrencyMismatchException;
import com.example.orders.domain.exception.DomainException;
import com.example.orders.domain.exception.EmptyOrderException;
import com.example.orders.domain.exception.InvalidOrderStateException;
import com.example.orders.domain.exception.InvalidQuantityException;
import com.example.orders.domain.exception.OrderNotFoundException;
import com.example.orders.domain.exception.ProductNotFoundException;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Convierte cualquier error en un Problem Details (RFC 9457).
 *
 * <p>La clase base ya traduce los errores propios de Spring MVC (JSON ilegible, parámetro con
 * tipo incorrecto, método no permitido...). Aquí se añaden los errores de negocio, el detalle
 * por campo de la validación y una red final para lo inesperado.
 */
@RestControllerAdvice
class RestExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

    @ExceptionHandler(DomainException.class)
    ProblemDetail handleDomainException(DomainException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(statusOf(exception), exception.getMessage());
        problem.setProperty("code", exception.code());
        return problem;
    }

    // Sin rama default a propósito: una excepción de dominio nueva obliga a decidir aquí su código HTTP.
    private static HttpStatus statusOf(DomainException exception) {
        return switch (exception) {
            case OrderNotFoundException e -> HttpStatus.NOT_FOUND;
            case InvalidOrderStateException e -> HttpStatus.CONFLICT;
            case EmptyOrderException e -> HttpStatus.CONFLICT;
            case ProductNotFoundException e -> HttpStatus.UNPROCESSABLE_CONTENT;
            case InvalidQuantityException e -> HttpStatus.UNPROCESSABLE_CONTENT;
            case CurrencyMismatchException e -> HttpStatus.UNPROCESSABLE_CONTENT;
        };
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception exception) {
        log.error("Unexpected error", exception);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        // Ordenados para que la misma petición reciba siempre la misma respuesta.
        List<FieldViolation> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldViolation(error.getField(), error.getDefaultMessage()))
                .sorted(Comparator.comparing(FieldViolation::field).thenComparing(FieldViolation::message))
                .toList();
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "The request has invalid fields");
        problem.setProperty("code", "validation-failed");
        problem.setProperty("errors", errors);
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    record FieldViolation(String field, String message) {}
}
