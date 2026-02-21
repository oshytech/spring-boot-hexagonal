package com.example.orders.application.port.in;

import com.example.orders.domain.model.CustomerId;
import com.example.orders.domain.model.Money;
import com.example.orders.domain.model.Order;
import com.example.orders.domain.model.OrderId;
import com.example.orders.domain.model.OrderLine;
import com.example.orders.domain.model.OrderStatus;
import com.example.orders.domain.model.Sku;
import java.time.Instant;
import java.util.List;

/**
 * Foto inmutable de un pedido. Los casos de uso devuelven esto y no el agregado, de modo que un
 * adaptador de entrada no puede cambiar el pedido fuera de un caso de uso.
 */
public record OrderView(
        OrderId id, CustomerId customerId, OrderStatus status, List<Line> lines, Money total, Instant createdAt) {

    public record Line(Sku sku, int quantity, Money unitPrice, Money subtotal) {

        static Line from(OrderLine line) {
            return new Line(line.sku(), line.quantity(), line.unitPrice(), line.subtotal());
        }
    }

    public static OrderView from(Order order) {
        return new OrderView(
                order.id(),
                order.customerId(),
                order.status(),
                order.lines().stream().map(Line::from).toList(),
                order.total(),
                order.createdAt());
    }
}
