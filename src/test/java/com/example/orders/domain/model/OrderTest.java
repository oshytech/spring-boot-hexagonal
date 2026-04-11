package com.example.orders.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.orders.domain.exception.CurrencyMismatchException;
import com.example.orders.domain.exception.EmptyOrderException;
import com.example.orders.domain.exception.InvalidOrderStateException;
import com.example.orders.domain.exception.InvalidQuantityException;
import java.time.Instant;
import java.util.Currency;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");
    private static final Currency EUR = Currency.getInstance("EUR");
    private static final Sku KEYBOARD = new Sku("KB-001");
    private static final Sku MOUSE = new Sku("MS-002");

    @Test
    void starts_as_an_empty_draft_with_a_total_of_zero() {
        OrderId id = OrderId.generate();
        CustomerId customerId = new CustomerId(UUID.randomUUID());

        Order order = Order.create(id, customerId, EUR, NOW);

        assertThat(order.id()).isEqualTo(id);
        assertThat(order.customerId()).isEqualTo(customerId);
        assertThat(order.status()).isEqualTo(OrderStatus.DRAFT);
        assertThat(order.lines()).isEmpty();
        assertThat(order.total()).isEqualTo(Money.of("0.00", "EUR"));
        assertThat(order.createdAt()).isEqualTo(NOW);
    }

    @Test
    void adds_lines_and_computes_the_total() {
        Order order = aDraft();

        order.addLine(KEYBOARD, 2, Money.of("49.90", "EUR"));
        order.addLine(MOUSE, 1, Money.of("19.95", "EUR"));

        assertThat(order.lines())
                .containsExactly(
                        new OrderLine(KEYBOARD, 2, Money.of("49.90", "EUR")),
                        new OrderLine(MOUSE, 1, Money.of("19.95", "EUR")));
        assertThat(order.total()).isEqualTo(Money.of("119.75", "EUR"));
    }

    @Test
    void merges_units_of_a_product_already_in_the_order_and_keeps_its_first_price() {
        Order order = aDraft();
        order.addLine(KEYBOARD, 2, Money.of("49.90", "EUR"));

        order.addLine(KEYBOARD, 3, Money.of("59.90", "EUR"));

        assertThat(order.lines()).containsExactly(new OrderLine(KEYBOARD, 5, Money.of("49.90", "EUR")));
    }

    @Test
    void rejects_a_line_priced_in_another_currency() {
        Order order = aDraft();

        assertThatThrownBy(() -> order.addLine(KEYBOARD, 1, Money.of("49.90", "USD")))
                .isInstanceOf(CurrencyMismatchException.class);
        assertThat(order.lines()).isEmpty();
    }

    @Test
    void rejects_a_quantity_below_one_or_above_the_maximum() {
        Order order = aDraft();

        assertThatThrownBy(() -> order.addLine(KEYBOARD, 0, Money.of("49.90", "EUR")))
                .isInstanceOf(InvalidQuantityException.class);
        assertThatThrownBy(() -> order.addLine(KEYBOARD, OrderLine.MAX_QUANTITY + 1, Money.of("49.90", "EUR")))
                .isInstanceOf(InvalidQuantityException.class);
        assertThat(order.lines()).isEmpty();
    }

    @Test
    void rejects_units_that_push_a_line_over_the_maximum() {
        Order order = aDraft();
        order.addLine(KEYBOARD, OrderLine.MAX_QUANTITY, Money.of("49.90", "EUR"));

        assertThatThrownBy(() -> order.addLine(KEYBOARD, 1, Money.of("49.90", "EUR")))
                .isInstanceOf(InvalidQuantityException.class);
        assertThat(order.lines())
                .singleElement()
                .extracting(OrderLine::quantity)
                .isEqualTo(OrderLine.MAX_QUANTITY);
    }

    @Test
    void confirms_a_draft_that_has_lines() {
        Order order = aDraft();
        order.addLine(KEYBOARD, 1, Money.of("49.90", "EUR"));

        order.confirm();

        assertThat(order.status()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void does_not_confirm_an_empty_order() {
        Order order = aDraft();

        assertThatThrownBy(order::confirm).isInstanceOf(EmptyOrderException.class);
        assertThat(order.status()).isEqualTo(OrderStatus.DRAFT);
    }

    @Test
    void does_not_confirm_an_order_twice() {
        Order order = aConfirmedOrder();

        assertThatThrownBy(order::confirm)
                .isInstanceOf(InvalidOrderStateException.class)
                .hasMessageContaining("cannot be confirmed because it is CONFIRMED");
    }

    @Test
    void does_not_add_lines_to_a_confirmed_order() {
        Order order = aConfirmedOrder();

        assertThatThrownBy(() -> order.addLine(MOUSE, 1, Money.of("19.95", "EUR")))
                .isInstanceOf(InvalidOrderStateException.class);
        assertThat(order.lines()).hasSize(1);
    }

    @Test
    void is_identified_by_its_id() {
        Order order = aDraft();
        Order sameOrderWithChanges =
                Order.restore(order.id(), order.customerId(), EUR, OrderStatus.CONFIRMED, order.lines(), NOW);

        assertThat(sameOrderWithChanges).isEqualTo(order).hasSameHashCodeAs(order);
        assertThat(aDraft()).isNotEqualTo(order);
    }

    private static Order aDraft() {
        return Order.create(OrderId.generate(), new CustomerId(UUID.randomUUID()), EUR, NOW);
    }

    private static Order aConfirmedOrder() {
        Order order = aDraft();
        order.addLine(KEYBOARD, 1, Money.of("49.90", "EUR"));
        order.confirm();
        return order;
    }
}
