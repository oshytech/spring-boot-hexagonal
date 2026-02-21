package com.example.orders.application.port.in;

import com.example.orders.domain.model.OrderId;
import com.example.orders.domain.model.Sku;
import java.util.Objects;

public interface AddOrderLineUseCase {

    OrderView addLine(Command command);

    record Command(OrderId orderId, Sku sku, int quantity) {

        public Command {
            Objects.requireNonNull(orderId, "orderId");
            Objects.requireNonNull(sku, "sku");
        }
    }
}
