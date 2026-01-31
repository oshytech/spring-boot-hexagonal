package com.example.orders.domain.exception;

import com.example.orders.domain.model.Sku;

public final class ProductNotFoundException extends DomainException {

    public ProductNotFoundException(Sku sku) {
        super("product-not-found", "Product %s is not in the catalog".formatted(sku));
    }
}
