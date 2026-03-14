package com.example.orders.infrastructure.adapter.in.rest;

import com.example.orders.domain.model.Sku;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

// Aquí solo se valida la forma de la petición (400). El tope de cantidad es una regla de negocio
// y la decide el dominio (422).
record AddOrderLineRequest(
        @NotNull @Size(max = Sku.MAX_LENGTH) @Pattern(regexp = Sku.FORMAT)
        String sku,

        @NotNull @Positive Integer quantity) {}
