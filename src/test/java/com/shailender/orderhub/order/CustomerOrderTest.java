package com.shailender.orderhub.order;

import com.shailender.orderhub.common.ConflictException;
import com.shailender.orderhub.product.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Business rules only: no Spring and no database. */
class CustomerOrderTest {

    private final Product shirt = new Product("SHIRT-1", "Shirt", new BigDecimal("499.50"), 3);
    private final CustomerOrder order = new CustomerOrder("buyer@example.com");

    @Test
    void addingAnItemReservesStockAndUpdatesTheTotal() {
        order.addItem(shirt, 2);

        assertThat(shirt.getStock()).isEqualTo(1);
        assertThat(order.getTotal()).isEqualByComparingTo("999.00");
    }

    @Test
    void cannotOrderMoreThanTheStock() {
        assertThatThrownBy(() -> order.addItem(shirt, 4)).isInstanceOf(ConflictException.class);

        assertThat(shirt.getStock()).isEqualTo(3);
        assertThat(order.getItems()).isEmpty();
    }

    @Test
    void shippedOrderCannotBeCancelled() {
        order.moveTo(OrderStatus.SHIPPED);

        assertThatThrownBy(() -> order.moveTo(OrderStatus.CANCELLED)).isInstanceOf(ConflictException.class);
    }
}
