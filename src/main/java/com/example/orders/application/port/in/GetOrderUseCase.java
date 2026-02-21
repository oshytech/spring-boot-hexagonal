package com.example.orders.application.port.in;

import com.example.orders.domain.model.OrderId;

public interface GetOrderUseCase {

    OrderView getOrder(OrderId orderId);
}
