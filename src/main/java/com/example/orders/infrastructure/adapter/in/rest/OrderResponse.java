package com.example.orders.infrastructure.adapter.in.rest;

import com.example.orders.application.port.in.OrderView;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Contrato JSON de un pedido. Todos los importes van en la divisa del pedido. */
record OrderResponse(
        UUID id,
        UUID customerId,
        String status,
        String currency,
        List<Line> lines,
        BigDecimal total,
        Instant createdAt) {

    record Line(String sku, int quantity, BigDecimal unitPrice, BigDecimal subtotal) {

        static Line from(OrderView.Line line) {
            return new Line(
                    line.sku().value(),
                    line.quantity(),
                    line.unitPrice().amount(),
                    line.subtotal().amount());
        }
    }

    static OrderResponse from(OrderView order) {
        return new OrderResponse(
                order.id().value(),
                order.customerId().value(),
                order.status().name(),
                order.total().currency().getCurrencyCode(),
                order.lines().stream().map(Line::from).toList(),
                order.total().amount(),
                order.createdAt());
    }
}
