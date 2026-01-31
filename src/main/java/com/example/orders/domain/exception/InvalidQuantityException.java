package com.example.orders.domain.exception;

import com.example.orders.domain.model.Sku;

public final class InvalidQuantityException extends DomainException {

    public InvalidQuantityException(Sku sku, int quantity, int maximum) {
        super(
                "invalid-quantity",
                "Quantity for product %s must be between 1 and %d, got %d".formatted(sku, maximum, quantity));
    }
}
