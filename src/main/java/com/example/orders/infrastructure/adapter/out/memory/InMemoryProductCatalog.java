package com.example.orders.infrastructure.adapter.out.memory;

import com.example.orders.application.port.out.ProductCatalog;
import com.example.orders.domain.model.Money;
import com.example.orders.domain.model.Sku;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Adaptador de salida con un catálogo fijo de tres productos, suficiente para probar la API. */
@Component
public class InMemoryProductCatalog implements ProductCatalog {

    private static final Map<Sku, Money> PRICES = Map.of(
            new Sku("KB-001"), Money.of("49.90", "EUR"),
            new Sku("MS-002"), Money.of("19.95", "EUR"),
            new Sku("HD-003"), Money.of("120.00", "EUR"));

    @Override
    public Optional<Money> priceOf(Sku sku) {
        return Optional.ofNullable(PRICES.get(sku));
    }
}
