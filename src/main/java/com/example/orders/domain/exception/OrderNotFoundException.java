package com.example.orders.domain.exception;

import com.example.orders.domain.model.OrderId;

public final class OrderNotFoundException extends DomainException {

    public OrderNotFoundException(OrderId orderId) {
        super("order-not-found", "Order %s does not exist".formatted(orderId));
    }
}
