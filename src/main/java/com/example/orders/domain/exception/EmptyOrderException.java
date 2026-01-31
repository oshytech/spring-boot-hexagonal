package com.example.orders.domain.exception;

import com.example.orders.domain.model.OrderId;

public final class EmptyOrderException extends DomainException {

    public EmptyOrderException(OrderId orderId) {
        super("empty-order", "Order %s cannot be confirmed because it has no lines".formatted(orderId));
    }
}
