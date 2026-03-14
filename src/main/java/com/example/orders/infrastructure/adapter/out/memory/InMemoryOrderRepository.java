package com.example.orders.infrastructure.adapter.out.memory;

import com.example.orders.application.port.out.OrderRepository;
import com.example.orders.domain.model.Order;
import com.example.orders.domain.model.OrderId;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Adaptador de salida que guarda los pedidos en memoria. Los datos se pierden al parar la
 * aplicación.
 *
 * <p>Guarda y devuelve copias, como haría una base de datos: un cambio en un pedido no queda
 * registrado hasta que el caso de uso llama a {@code save}.
 */
@Component
public class InMemoryOrderRepository implements OrderRepository {

    private final Map<OrderId, Order> orders = new ConcurrentHashMap<>();

    @Override
    public Optional<Order> findById(OrderId id) {
        return Optional.ofNullable(orders.get(id)).map(InMemoryOrderRepository::copyOf);
    }

    @Override
    public void save(Order order) {
        orders.put(order.id(), copyOf(order));
    }

    private static Order copyOf(Order order) {
        return Order.restore(
                order.id(), order.customerId(), order.currency(), order.status(), order.lines(), order.createdAt());
    }
}
