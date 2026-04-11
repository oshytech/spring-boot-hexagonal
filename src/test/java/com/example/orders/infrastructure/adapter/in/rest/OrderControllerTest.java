package com.example.orders.infrastructure.adapter.in.rest;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.orders.application.port.in.AddOrderLineUseCase;
import com.example.orders.application.port.in.ConfirmOrderUseCase;
import com.example.orders.application.port.in.CreateOrderUseCase;
import com.example.orders.application.port.in.GetOrderUseCase;
import com.example.orders.application.port.out.OrderRepository;
import com.example.orders.application.port.out.ProductCatalog;
import com.example.orders.application.service.AddOrderLineService;
import com.example.orders.application.service.ConfirmOrderService;
import com.example.orders.application.service.CreateOrderService;
import com.example.orders.application.service.GetOrderService;
import com.example.orders.domain.model.CustomerId;
import com.example.orders.domain.model.Money;
import com.example.orders.domain.model.Order;
import com.example.orders.domain.model.OrderId;
import com.example.orders.domain.model.Sku;
import com.example.orders.infrastructure.adapter.out.memory.InMemoryOrderRepository;
import com.example.orders.infrastructure.adapter.out.memory.InMemoryProductCatalog;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Currency;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * Test de slice web: arranca solo Spring MVC, el controlador y el traductor de errores. Los
 * casos de uso son los reales sobre los adaptadores en memoria, así que las respuestas de error
 * salen de excepciones de dominio de verdad.
 */
@WebMvcTest(OrderController.class)
@Import({InMemoryOrderRepository.class, InMemoryProductCatalog.class})
class OrderControllerTest {

    private static final Instant NOW = Instant.parse("2026-03-01T09:30:00Z");
    private static final String ORDERS = "/api/v1/orders";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private OrderRepository orders;

    @Test
    void creates_an_empty_draft_and_returns_its_location() {
        UUID customerId = UUID.randomUUID();

        MvcTestResult result = mvc.post()
                .uri(ORDERS)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"customerId": "%s", "currency": "EUR"}
                        """.formatted(customerId))
                .exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED);
        String location = result.getResponse().getHeader("Location");
        assertThat(location).startsWith("http://localhost" + ORDERS + "/");
        String orderId = location.substring(location.lastIndexOf('/') + 1);
        assertThat(result).bodyJson().isLenientlyEqualTo("""
                {
                  "id": "%s",
                  "customerId": "%s",
                  "status": "DRAFT",
                  "currency": "EUR",
                  "lines": [],
                  "total": 0.00,
                  "createdAt": "2026-03-01T09:30:00Z"
                }
                """.formatted(orderId, customerId));
        assertThat(orders.findById(new OrderId(UUID.fromString(orderId)))).isPresent();
    }

    @Test
    void answers_400_with_the_invalid_fields_when_the_request_is_incomplete() {
        MvcTestResult result = mvc.post()
                .uri(ORDERS)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().isLenientlyEqualTo("""
                {
                  "status": 400,
                  "title": "Bad Request",
                  "detail": "The request has invalid fields",
                  "code": "validation-failed",
                  "errors": [
                    {"field": "currency", "message": "must not be null"},
                    {"field": "customerId", "message": "must not be null"}
                  ]
                }
                """);
    }

    @Test
    void answers_400_when_the_currency_does_not_exist() {
        MvcTestResult result = mvc.post()
                .uri(ORDERS)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"customerId": "%s", "currency": "EURO"}
                        """.formatted(UUID.randomUUID()))
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void adds_a_line_with_the_price_of_the_catalog() {
        Order order = stored(aDraft());

        MvcTestResult result = addLine(order, """
                {"sku": "KB-001", "quantity": 2}
                """);

        assertThat(result).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {
                  "status": "DRAFT",
                  "lines": [{"sku": "KB-001", "quantity": 2, "unitPrice": 49.90, "subtotal": 99.80}],
                  "total": 99.80
                }
                """);
    }

    @Test
    void answers_422_when_the_product_is_not_in_the_catalog() {
        Order order = stored(aDraft());

        MvcTestResult result = addLine(order, """
                {"sku": "UNKNOWN", "quantity": 1}
                """);

        assertThat(result)
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("product-not-found");
    }

    @Test
    void answers_422_when_the_quantity_exceeds_the_maximum() {
        Order order = stored(aDraft());

        MvcTestResult result = addLine(order, """
                {"sku": "KB-001", "quantity": 1001}
                """);

        assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("invalid-quantity");
    }

    @Test
    void confirms_an_order() {
        Order order = stored(aDraftWithOneLine());

        MvcTestResult result =
                mvc.post().uri(ORDERS + "/{id}/confirm", order.id().value()).exchange();

        assertThat(result).hasStatusOk().bodyJson().extractingPath("$.status").isEqualTo("CONFIRMED");
    }

    @Test
    void answers_409_when_confirming_an_empty_order() {
        Order order = stored(aDraft());

        MvcTestResult result =
                mvc.post().uri(ORDERS + "/{id}/confirm", order.id().value()).exchange();

        assertThat(result).hasStatus(HttpStatus.CONFLICT).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().isLenientlyEqualTo("""
                {
                  "status": 409,
                  "title": "Conflict",
                  "detail": "Order %s cannot be confirmed because it has no lines",
                  "code": "empty-order"
                }
                """.formatted(order.id()));
    }

    @Test
    void answers_409_when_adding_a_line_to_a_confirmed_order() {
        Order order = aDraftWithOneLine();
        order.confirm();
        stored(order);

        MvcTestResult result = addLine(order, """
                {"sku": "MS-002", "quantity": 1}
                """);

        assertThat(result).hasStatus(HttpStatus.CONFLICT);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("invalid-order-state");
    }

    @Test
    void returns_an_order_with_its_lines_and_total() {
        Order order = stored(aDraftWithOneLine());

        MvcTestResult result =
                mvc.get().uri(ORDERS + "/{id}", order.id().value()).exchange();

        assertThat(result).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {
                  "id": "%s",
                  "customerId": "%s",
                  "status": "DRAFT",
                  "currency": "EUR",
                  "lines": [{"sku": "KB-001", "quantity": 1, "unitPrice": 49.90, "subtotal": 49.90}],
                  "total": 49.90,
                  "createdAt": "2026-03-01T09:30:00Z"
                }
                """.formatted(order.id(), order.customerId()));
    }

    @Test
    void answers_404_when_the_order_does_not_exist() {
        UUID unknown = UUID.randomUUID();

        MvcTestResult result = mvc.get().uri(ORDERS + "/{id}", unknown).exchange();

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("order-not-found");
    }

    @Test
    void answers_400_when_the_order_id_is_not_a_uuid() {
        MvcTestResult result = mvc.get().uri(ORDERS + "/not-a-uuid").exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    private MvcTestResult addLine(Order order, String body) {
        return mvc.post()
                .uri(ORDERS + "/{id}/lines", order.id().value())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }

    private Order stored(Order order) {
        orders.save(order);
        return order;
    }

    private static Order aDraft() {
        return Order.create(OrderId.generate(), new CustomerId(UUID.randomUUID()), Currency.getInstance("EUR"), NOW);
    }

    private static Order aDraftWithOneLine() {
        Order order = aDraft();
        order.addLine(new Sku("KB-001"), 1, Money.of("49.90", "EUR"));
        return order;
    }

    /** Los mismos casos de uso que monta la aplicación, con un reloj fijo. */
    @TestConfiguration(proxyBeanMethods = false)
    static class UseCases {

        @Bean
        Clock clock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }

        @Bean
        CreateOrderUseCase createOrder(OrderRepository orders, Clock clock) {
            return new CreateOrderService(orders, clock);
        }

        @Bean
        AddOrderLineUseCase addOrderLine(OrderRepository orders, ProductCatalog catalog) {
            return new AddOrderLineService(orders, catalog);
        }

        @Bean
        ConfirmOrderUseCase confirmOrder(OrderRepository orders) {
            return new ConfirmOrderService(orders);
        }

        @Bean
        GetOrderUseCase getOrder(OrderRepository orders) {
            return new GetOrderService(orders);
        }
    }
}
