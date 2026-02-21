package com.example.orders.application.port.out;

import com.example.orders.domain.model.Money;
import com.example.orders.domain.model.Sku;
import java.util.Optional;

/** Precio vigente de un producto. Vacío si el producto no existe. */
public interface ProductCatalog {

    Optional<Money> priceOf(Sku sku);
}
