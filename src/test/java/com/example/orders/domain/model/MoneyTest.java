package com.example.orders.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.orders.domain.exception.CurrencyMismatchException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void keeps_the_decimal_places_of_its_currency() {
        assertThat(Money.of("10.5", "EUR")).isEqualTo(Money.of("10.50", "EUR"));
        assertThat(Money.of("10.5", "EUR").amount()).isEqualTo(new BigDecimal("10.50"));
        assertThat(Money.of("1500", "JPY").amount()).isEqualTo(new BigDecimal("1500"));
    }

    @Test
    void rejects_a_negative_amount() {
        assertThatThrownBy(() -> Money.of("-0.01", "EUR")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejects_more_decimal_places_than_the_currency_admits() {
        assertThatThrownBy(() -> Money.of("10.001", "EUR")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Money.of("10.5", "JPY")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void adds_amounts_in_the_same_currency() {
        assertThat(Money.of("49.90", "EUR").plus(Money.of("19.95", "EUR"))).isEqualTo(Money.of("69.85", "EUR"));
    }

    @Test
    void does_not_add_amounts_in_different_currencies() {
        assertThatThrownBy(() -> Money.of("1.00", "EUR").plus(Money.of("1.00", "USD")))
                .isInstanceOf(CurrencyMismatchException.class);
    }

    @Test
    void multiplies_by_a_number_of_units() {
        assertThat(Money.of("19.95", "EUR").times(3)).isEqualTo(Money.of("59.85", "EUR"));
        assertThat(Money.of("19.95", "EUR").times(0)).isEqualTo(Money.of("0.00", "EUR"));
        assertThatThrownBy(() -> Money.of("19.95", "EUR").times(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void prints_amount_and_currency() {
        assertThat(Money.of("5", "EUR")).hasToString("5.00 EUR");
    }
}
