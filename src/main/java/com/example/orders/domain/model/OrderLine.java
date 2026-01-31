package com.example.orders.domain.model;

import com.example.orders.domain.exception.InvalidQuantityException;
import java.util.Objects;

/** Línea de pedido. El precio unitario es el del momento en que el producto entró en el pedido. */
public record OrderLine(Sku sku, int quantity, Money unitPrice) {

    public static final int MAX_QUANTITY = 1_000;

    public OrderLine {
        Objects.requireNonNull(sku, "sku");
        Objects.requireNonNull(unitPrice, "unitPrice");
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new InvalidQuantityException(sku, quantity, MAX_QUANTITY);
        }
    }

    public Money subtotal() {
        return unitPrice.times(quantity);
    }

    OrderLine increasedBy(int additionalQuantity) {
        if (additionalQuantity < 1 || additionalQuantity > MAX_QUANTITY) {
            throw new InvalidQuantityException(sku, additionalQuantity, MAX_QUANTITY);
        }
        return new OrderLine(sku, quantity + additionalQuantity, unitPrice);
    }
}
