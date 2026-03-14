package com.example.orders.infrastructure.adapter.in.rest;

import jakarta.validation.constraints.NotNull;
import java.util.Currency;
import java.util.UUID;

// Un UUID o un código de divisa mal escritos no llegan aquí: fallan al leer el JSON y la
// respuesta es un 400.
record CreateOrderRequest(@NotNull UUID customerId, @NotNull Currency currency) {}
