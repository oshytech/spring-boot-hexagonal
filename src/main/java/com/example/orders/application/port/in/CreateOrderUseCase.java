package com.example.orders.application.port.in;

import com.example.orders.domain.model.CustomerId;
import java.util.Currency;
import java.util.Objects;

public interface CreateOrderUseCase {

    OrderView createOrder(Command command);

    record Command(CustomerId customerId, Currency currency) {

        public Command {
            Objects.requireNonNull(customerId, "customerId");
            Objects.requireNonNull(currency, "currency");
        }
    }
}
