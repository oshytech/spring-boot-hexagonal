package com.example.orders.application.port.in;

import com.example.orders.domain.model.OrderId;

public interface ConfirmOrderUseCase {

    OrderView confirm(OrderId orderId);
}
