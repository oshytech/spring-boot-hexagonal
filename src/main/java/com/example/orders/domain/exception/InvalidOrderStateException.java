package com.example.orders.domain.exception;

import com.example.orders.domain.model.OrderId;
import com.example.orders.domain.model.OrderStatus;

public final class InvalidOrderStateException extends DomainException {

    public InvalidOrderStateException(OrderId orderId, OrderStatus currentStatus, String attemptedAction) {
        super(
                "invalid-order-state",
                "Order %s cannot %s because it is %s".formatted(orderId, attemptedAction, currentStatus));
    }
}
