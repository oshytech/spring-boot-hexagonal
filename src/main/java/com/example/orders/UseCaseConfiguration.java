package com.example.orders;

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
import java.time.Clock;
import java.time.ZoneOffset;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Único sitio donde se construyen los casos de uso. Los servicios de application no llevan
 * anotaciones de Spring, así que se registran aquí a mano, cada uno con su interfaz (el puerto
 * de entrada).
 */
@Configuration(proxyBeanMethods = false)
class UseCaseConfiguration {

    @Bean
    Clock clock() {
        return Clock.tickMillis(ZoneOffset.UTC);
    }

    @Bean
    CreateOrderUseCase createOrderUseCase(OrderRepository orders, Clock clock) {
        return new CreateOrderService(orders, clock);
    }

    @Bean
    AddOrderLineUseCase addOrderLineUseCase(OrderRepository orders, ProductCatalog catalog) {
        return new AddOrderLineService(orders, catalog);
    }

    @Bean
    ConfirmOrderUseCase confirmOrderUseCase(OrderRepository orders) {
        return new ConfirmOrderService(orders);
    }

    @Bean
    GetOrderUseCase getOrderUseCase(OrderRepository orders) {
        return new GetOrderService(orders);
    }
}
