package com.shailender.orderhub.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(Long id, String customerEmail, OrderStatus status, BigDecimal total,
                            Instant createdAt, List<Item> items) {

    public record Item(Long productId, String sku, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
    }

    static OrderResponse from(CustomerOrder order) {
        List<Item> items = order.getItems().stream()
                .map(i -> new Item(i.getProduct().getId(), i.getProduct().getSku(), i.getQuantity(),
                        i.getUnitPrice(), i.lineTotal()))
                .toList();
        return new OrderResponse(order.getId(), order.getCustomerEmail(), order.getStatus(), order.getTotal(),
                order.getCreatedAt(), items);
    }
}
