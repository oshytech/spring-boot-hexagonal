package com.example.orders.domain.exception;

/**
 * Raíz de los errores de negocio. Es una jerarquía sellada para que el adaptador REST pueda
 * traducirla con un {@code switch} exhaustivo: si añades una excepción y no decides su código
 * HTTP, el proyecto no compila.
 *
 * <p>{@link #code()} es un identificador estable pensado para los clientes de la API. El mensaje
 * es para personas y puede cambiar.
 */
public abstract sealed class DomainException extends RuntimeException
        permits CurrencyMismatchException,
                EmptyOrderException,
                InvalidOrderStateException,
                InvalidQuantityException,
                OrderNotFoundException,
                ProductNotFoundException {

    private final String code;

    protected DomainException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
