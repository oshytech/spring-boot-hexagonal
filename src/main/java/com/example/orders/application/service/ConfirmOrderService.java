package com.example.orders.application.service;

import com.example.orders.application.port.in.ConfirmOrderUseCase;
import com.example.orders.application.port.in.OrderView;
import com.example.orders.application.port.out.OrderRepository;
import com.example.orders.domain.exception.OrderNotFoundException;
import com.example.orders.domain.model.Order;
import com.example.orders.domain.model.OrderId;

public class ConfirmOrderService implements ConfirmOrderUseCase {

    private final OrderRepository orders;

    public ConfirmOrderService(OrderRepository orders) {
        this.orders = orders;
    }

    @Override
    public OrderView confirm(OrderId orderId) {
        Order order = orders.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
        order.confirm();
        orders.save(order);
        return OrderView.from(order);
    }
}
