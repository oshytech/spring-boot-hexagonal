package com.example.orders.domain.exception;

import java.util.Currency;

public final class CurrencyMismatchException extends DomainException {

    public CurrencyMismatchException(Currency expected, Currency actual) {
        super("currency-mismatch", "Expected an amount in %s but got %s".formatted(expected, actual));
    }
}
