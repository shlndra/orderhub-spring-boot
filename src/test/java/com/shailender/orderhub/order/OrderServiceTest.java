package com.shailender.orderhub.order;

import com.shailender.orderhub.common.NotFoundException;
import com.shailender.orderhub.product.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orders;
    @Mock
    private ProductRepository products;
    @InjectMocks
    private OrderService service;

    @Test
    void unknownProductIsRejectedAndNothingIsSaved() {
        when(products.findAllForUpdate(anyCollection())).thenReturn(List.of());
        OrderRequest request = new OrderRequest("buyer@example.com", List.of(new OrderRequest.Line(99L, 1)));

        assertThatThrownBy(() -> service.place(request)).isInstanceOf(NotFoundException.class);

        verify(orders, never()).save(any());
    }
}
