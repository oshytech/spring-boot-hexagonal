package com.example.orders.application.port.out;

import com.example.orders.domain.model.Order;
import com.example.orders.domain.model.OrderId;
import java.util.Optional;

/** Lo que la aplicación necesita para guardar pedidos. No dice dónde ni cómo. */
public interface OrderRepository {

    Optional<Order> findById(OrderId id);

    void save(Order order);
}
