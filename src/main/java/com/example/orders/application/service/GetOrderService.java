package com.example.orders.application.service;

import com.example.orders.application.port.in.GetOrderUseCase;
import com.example.orders.application.port.in.OrderView;
import com.example.orders.application.port.out.OrderRepository;
import com.example.orders.domain.exception.OrderNotFoundException;
import com.example.orders.domain.model.OrderId;

public class GetOrderService implements GetOrderUseCase {

    private final OrderRepository orders;

    public GetOrderService(OrderRepository orders) {
        this.orders = orders;
    }

    @Override
    public OrderView getOrder(OrderId orderId) {
        return orders.findById(orderId).map(OrderView::from).orElseThrow(() -> new OrderNotFoundException(orderId));
    }
}
