package com.shailender.orderhub.order;

import java.math.BigDecimal;
import java.time.Instant;

/** List view of an order. It has no items, so listing orders does not load them. */
public record OrderSummary(Long id, String customerEmail, OrderStatus status, BigDecimal total, Instant createdAt) {

    static OrderSummary from(CustomerOrder o) {
        return new OrderSummary(o.getId(), o.getCustomerEmail(), o.getStatus(), o.getTotal(), o.getCreatedAt());
    }
}
