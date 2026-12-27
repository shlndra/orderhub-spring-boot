package com.shailender.orderhub;

import com.shailender.orderhub.common.ConflictException;
import com.shailender.orderhub.order.OrderRepository;
import com.shailender.orderhub.order.OrderRequest;
import com.shailender.orderhub.order.OrderResponse;
import com.shailender.orderhub.order.OrderService;
import com.shailender.orderhub.product.Product;
import com.shailender.orderhub.product.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Full stack: HTTP, services, Hibernate and an in-memory database. */
@SpringBootTest
@AutoConfigureMockMvc
class OrderApiTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private OrderService service;
    @Autowired
    private OrderRepository orders;
    @Autowired
    private ProductRepository products;

    private Long shirtId;
    private Long capId;

    @BeforeEach
    void setUp() {
        orders.deleteAll();
        products.deleteAll();
        shirtId = products.save(new Product("SHIRT-1", "Shirt", new BigDecimal("499.00"), 5)).getId();
        capId = products.save(new Product("CAP-1", "Cap", new BigDecimal("199.00"), 1)).getId();
    }

    @Test
    void placingAnOrderReturnsTheTotalAndReducesStock() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content("""
                        {"customerEmail":"buyer@example.com","items":[
                          {"productId":%d,"quantity":2},{"productId":%d,"quantity":1}]}
                        """.formatted(shirtId, capId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.total").value(1197.0))
                .andExpect(jsonPath("$.items.length()").value(2));

        assertThat(stockOf(shirtId)).isEqualTo(3);
        assertThat(stockOf(capId)).isZero();
    }

    @Test
    void ifOneLineIsOutOfStockNothingIsReserved() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content("""
                        {"customerEmail":"buyer@example.com","items":[
                          {"productId":%d,"quantity":2},{"productId":%d,"quantity":9}]}
                        """.formatted(shirtId, capId)))
                .andExpect(status().isConflict());

        assertThat(stockOf(shirtId)).isEqualTo(5);
        assertThat(orders.count()).isZero();
    }

    @Test
    void cancellingReturnsTheStockOnce() throws Exception {
        OrderResponse order = service.place(request(shirtId, 2));
        String cancel = "{\"status\":\"CANCELLED\"}";

        mvc.perform(patch("/api/orders/{id}/status", order.id())
                .contentType(MediaType.APPLICATION_JSON).content(cancel)).andExpect(status().isOk());
        mvc.perform(patch("/api/orders/{id}/status", order.id())
                .contentType(MediaType.APPLICATION_JSON).content(cancel)).andExpect(status().isConflict());

        assertThat(stockOf(shirtId)).isEqualTo(5);
    }

    @Test
    void invalidRequestListsTheFieldErrors() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerEmail\":\"not-an-email\",\"items\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerEmail").exists())
                .andExpect(jsonPath("$.errors.items").exists());
    }

    @Test
    void unknownOrderIsNotFound() throws Exception {
        mvc.perform(get("/api/orders/{id}", 999_999)).andExpect(status().isNotFound());
    }

    @Test
    void parallelOrdersNeverSellMoreThanTheStock() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<Boolean>> buyers = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                buyers.add(() -> {
                    try {
                        service.place(request(shirtId, 1));
                        return true;
                    } catch (ConflictException soldOut) {
                        return false;
                    }
                });
            }
            int sold = 0;
            for (Future<Boolean> result : pool.invokeAll(buyers)) {
                if (result.get()) {
                    sold++;
                }
            }
            assertThat(sold).isEqualTo(5);
            assertThat(stockOf(shirtId)).isZero();
        } finally {
            pool.shutdown();
        }
    }

    private static OrderRequest request(Long productId, int quantity) {
        return new OrderRequest("buyer@example.com", List.of(new OrderRequest.Line(productId, quantity)));
    }

    private int stockOf(Long productId) {
        return products.findById(productId).orElseThrow().getStock();
    }
}
