package com.example.orders.domain.model;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Código de producto. El formato es público para que el adaptador REST valide con la misma regla
 * y responda con un error de validación antes de llegar al dominio.
 */
public record Sku(String value) {

    public static final String FORMAT = "[A-Z0-9]+(-[A-Z0-9]+)*";
    public static final int MAX_LENGTH = 40;

    private static final Pattern PATTERN = Pattern.compile(FORMAT);

    public Sku {
        Objects.requireNonNull(value, "value");
        if (value.length() > MAX_LENGTH || !PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid SKU: '" + value + "'");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
