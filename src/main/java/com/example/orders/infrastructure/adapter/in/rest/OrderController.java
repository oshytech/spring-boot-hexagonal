package com.example.orders.infrastructure.adapter.in.rest;

import com.example.orders.application.port.in.AddOrderLineUseCase;
import com.example.orders.application.port.in.ConfirmOrderUseCase;
import com.example.orders.application.port.in.CreateOrderUseCase;
import com.example.orders.application.port.in.GetOrderUseCase;
import com.example.orders.application.port.in.OrderView;
import com.example.orders.domain.model.CustomerId;
import com.example.orders.domain.model.OrderId;
import com.example.orders.domain.model.Sku;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Adaptador de entrada HTTP. Traduce JSON a comandos, llama a un caso de uso y traduce el
 * resultado. No contiene reglas de negocio ni captura excepciones: de eso se ocupa
 * {@link RestExceptionHandler}.
 */
@RestController
@RequestMapping("/api/v1/orders")
class OrderController {

    private final CreateOrderUseCase createOrder;
    private final AddOrderLineUseCase addOrderLine;
    private final ConfirmOrderUseCase confirmOrder;
    private final GetOrderUseCase getOrder;

    OrderController(
            CreateOrderUseCase createOrder,
            AddOrderLineUseCase addOrderLine,
            ConfirmOrderUseCase confirmOrder,
            GetOrderUseCase getOrder) {
        this.createOrder = createOrder;
        this.addOrderLine = addOrderLine;
        this.confirmOrder = confirmOrder;
        this.getOrder = getOrder;
    }

    @PostMapping
    ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        OrderView order = createOrder.createOrder(
                new CreateOrderUseCase.Command(new CustomerId(request.customerId()), request.currency()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{orderId}")
                .buildAndExpand(order.id().value())
                .toUri();
        return ResponseEntity.created(location).body(OrderResponse.from(order));
    }

    @GetMapping("/{orderId}")
    OrderResponse get(@PathVariable UUID orderId) {
        return OrderResponse.from(getOrder.getOrder(new OrderId(orderId)));
    }

    @PostMapping("/{orderId}/lines")
    OrderResponse addLine(@PathVariable UUID orderId, @Valid @RequestBody AddOrderLineRequest request) {
        return OrderResponse.from(addOrderLine.addLine(
                new AddOrderLineUseCase.Command(new OrderId(orderId), new Sku(request.sku()), request.quantity())));
    }

    @PostMapping("/{orderId}/confirm")
    OrderResponse confirm(@PathVariable UUID orderId) {
        return OrderResponse.from(confirmOrder.confirm(new OrderId(orderId)));
    }
}
