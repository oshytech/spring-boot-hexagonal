package com.example.orders.application.service;

import com.example.orders.application.port.in.CreateOrderUseCase;
import com.example.orders.application.port.in.OrderView;
import com.example.orders.application.port.out.OrderRepository;
import com.example.orders.domain.model.Order;
import com.example.orders.domain.model.OrderId;
import java.time.Clock;

public class CreateOrderService implements CreateOrderUseCase {

    private final OrderRepository orders;
    private final Clock clock;

    public CreateOrderService(OrderRepository orders, Clock clock) {
        this.orders = orders;
        this.clock = clock;
    }

    @Override
    public OrderView createOrder(Command command) {
        Order order = Order.create(OrderId.generate(), command.customerId(), command.currency(), clock.instant());
        orders.save(order);
        return OrderView.from(order);
    }
}
