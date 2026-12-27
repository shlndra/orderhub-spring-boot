package com.shailender.orderhub.order;

import com.shailender.orderhub.common.NotFoundException;
import com.shailender.orderhub.common.PageResponse;
import com.shailender.orderhub.product.Product;
import com.shailender.orderhub.product.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final ProductRepository products;

    public OrderService(OrderRepository orders, ProductRepository products) {
        this.orders = orders;
        this.products = products;
    }

    /** All or nothing: if any line is out of stock, the transaction rolls back every reservation. */
    @Transactional
    public OrderResponse place(OrderRequest request) {
        // The same product may appear on two lines, so add the quantities together first.
        Map<Long, Integer> quantities = new TreeMap<>();
        for (OrderRequest.Line line : request.items()) {
            quantities.merge(line.productId(), line.quantity(), Math::addExact);
        }
        Map<Long, Product> locked = lockProducts(quantities);

        CustomerOrder order = new CustomerOrder(request.customerEmail());
        quantities.forEach((productId, quantity) -> {
            Product product = locked.get(productId);
            if (product == null) {
                throw new NotFoundException("Product not found: " + productId);
            }
            order.addItem(product, quantity);
        });
        return OrderResponse.from(orders.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id) {
        return orders.findWithItemsById(id).map(OrderResponse::from).orElseThrow(() -> notFound(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSummary> list(OrderStatus status, Pageable pageable) {
        Page<CustomerOrder> page = status == null ? orders.findAll(pageable) : orders.findByStatus(status, pageable);
        return PageResponse.from(page.map(OrderSummary::from));
    }

    /** Cancelling an order returns its units to stock. */
    @Transactional
    public OrderResponse changeStatus(Long id, OrderStatus next) {
        CustomerOrder order = orders.findForUpdate(id).orElseThrow(() -> notFound(id));
        order.moveTo(next);
        if (next == OrderStatus.CANCELLED) {
            Map<Long, Integer> quantities = new TreeMap<>();
            order.getItems().forEach(i -> quantities.merge(i.getProduct().getId(), i.getQuantity(), Integer::sum));
            Map<Long, Product> locked = lockProducts(quantities);
            quantities.forEach((productId, quantity) -> locked.get(productId).restock(quantity));
        }
        return OrderResponse.from(order);
    }

    private Map<Long, Product> lockProducts(Map<Long, Integer> quantities) {
        return products.findAllForUpdate(quantities.keySet()).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
    }

    private static NotFoundException notFound(Long id) {
        return new NotFoundException("Order not found: " + id);
    }
}
