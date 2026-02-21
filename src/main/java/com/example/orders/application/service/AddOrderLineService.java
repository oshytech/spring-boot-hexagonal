package com.example.orders.application.service;

import com.example.orders.application.port.in.AddOrderLineUseCase;
import com.example.orders.application.port.in.OrderView;
import com.example.orders.application.port.out.OrderRepository;
import com.example.orders.application.port.out.ProductCatalog;
import com.example.orders.domain.exception.OrderNotFoundException;
import com.example.orders.domain.exception.ProductNotFoundException;
import com.example.orders.domain.model.Money;
import com.example.orders.domain.model.Order;

public class AddOrderLineService implements AddOrderLineUseCase {

    private final OrderRepository orders;
    private final ProductCatalog catalog;

    public AddOrderLineService(OrderRepository orders, ProductCatalog catalog) {
        this.orders = orders;
        this.catalog = catalog;
    }

    @Override
    public OrderView addLine(Command command) {
        Order order =
                orders.findById(command.orderId()).orElseThrow(() -> new OrderNotFoundException(command.orderId()));
        // El precio lo pone el catálogo, nunca el cliente de la API.
        Money unitPrice = catalog.priceOf(command.sku()).orElseThrow(() -> new ProductNotFoundException(command.sku()));
        order.addLine(command.sku(), command.quantity(), unitPrice);
        orders.save(order);
        return OrderView.from(order);
    }
}
