package com.example.orders;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Arranca la aplicación entera para comprobar el cableado real de casos de uso y adaptadores. */
@SpringBootTest
@AutoConfigureMockMvc
class OrdersApplicationTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void creates_an_order_adds_a_line_confirms_it_and_reads_it_back() {
        MvcTestResult created = mvc.post()
                .uri("/api/v1/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"customerId": "3f2b8c1e-5d47-4a8e-9c61-2b7f0e4d9a10", "currency": "EUR"}
                        """)
                .exchange();
        assertThat(created).hasStatus(HttpStatus.CREATED);
        String order = created.getResponse().getHeader("Location");

        assertThat(mvc.post()
                        .uri(order + "/lines")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku": "KB-001", "quantity": 2}
                                """)
                        .exchange())
                .hasStatusOk();
        assertThat(mvc.post().uri(order + "/confirm").exchange()).hasStatusOk();

        assertThat(mvc.get().uri(order).exchange()).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {
                  "status": "CONFIRMED",
                  "currency": "EUR",
                  "lines": [{"sku": "KB-001", "quantity": 2, "unitPrice": 49.90, "subtotal": 99.80}],
                  "total": 99.80
                }
                """);
    }
}
