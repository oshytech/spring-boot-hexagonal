package com.example.orders.domain.model;

import com.example.orders.domain.exception.CurrencyMismatchException;
import com.example.orders.domain.exception.EmptyOrderException;
import com.example.orders.domain.exception.InvalidOrderStateException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Objects;

/**
 * Agregado de pedido. Todas las reglas de negocio se comprueban aquí: quien llama (un caso de
 * uso) solo decide qué operación invocar y cuándo guardar.
 *
 * <p>La divisa se fija al crear el pedido. Eso permite calcular el total de un pedido vacío y
 * rechazar una línea en otra divisa sin mirar las demás.
 */
public final class Order {

    private final OrderId id;
    private final CustomerId customerId;
    private final Currency currency;
    private final Instant createdAt;
    private final List<OrderLine> lines;
    private OrderStatus status;

    private Order(
            OrderId id,
            CustomerId customerId,
            Currency currency,
            OrderStatus status,
            List<OrderLine> lines,
            Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.customerId = Objects.requireNonNull(customerId, "customerId");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.status = Objects.requireNonNull(status, "status");
        this.lines = new ArrayList<>(Objects.requireNonNull(lines, "lines"));
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public static Order create(OrderId id, CustomerId customerId, Currency currency, Instant now) {
        return new Order(id, customerId, currency, OrderStatus.DRAFT, List.of(), now);
    }

    /** Reconstruye un pedido que ya existía, por ejemplo al leerlo de donde esté guardado. */
    public static Order restore(
            OrderId id,
            CustomerId customerId,
            Currency currency,
            OrderStatus status,
            List<OrderLine> lines,
            Instant createdAt) {
        return new Order(id, customerId, currency, status, lines, createdAt);
    }

    /**
     * Añade unidades de un producto. Si el producto ya está en el pedido se suman a su línea, que
     * conserva el precio con el que entró.
     */
    public void addLine(Sku sku, int quantity, Money unitPrice) {
        requireDraft("add a line");
        if (!unitPrice.currency().equals(currency)) {
            throw new CurrencyMismatchException(currency, unitPrice.currency());
        }
        int index = indexOf(sku);
        if (index < 0) {
            lines.add(new OrderLine(sku, quantity, unitPrice));
        } else {
            lines.set(index, lines.get(index).increasedBy(quantity));
        }
    }

    public void confirm() {
        requireDraft("be confirmed");
        if (lines.isEmpty()) {
            throw new EmptyOrderException(id);
        }
        status = OrderStatus.CONFIRMED;
    }

    public Money total() {
        Money total = Money.zero(currency);
        for (OrderLine line : lines) {
            total = total.plus(line.subtotal());
        }
        return total;
    }

    public OrderId id() {
        return id;
    }

    public CustomerId customerId() {
        return customerId;
    }

    public Currency currency() {
        return currency;
    }

    public OrderStatus status() {
        return status;
    }

    public List<OrderLine> lines() {
        return List.copyOf(lines);
    }

    public Instant createdAt() {
        return createdAt;
    }

    private void requireDraft(String action) {
        if (status != OrderStatus.DRAFT) {
            throw new InvalidOrderStateException(id, status, action);
        }
    }

    private int indexOf(Sku sku) {
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).sku().equals(sku)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Order order && id.equals(order.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Order[id=%s, status=%s, lines=%d]".formatted(id, status, lines.size());
    }
}
