package com.shailender.orderhub.product;

import com.shailender.orderhub.common.ConflictException;
import com.shailender.orderhub.common.NotFoundException;
import com.shailender.orderhub.common.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        if (products.existsBySku(request.sku())) {
            throw new ConflictException("SKU already exists: " + request.sku());
        }
        Product product = new Product(request.sku(), request.name(), request.price(), request.stock());
        return ProductResponse.from(products.save(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        return products.findById(id).map(ProductResponse::from)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> list(Pageable pageable) {
        return PageResponse.from(products.findAll(pageable).map(ProductResponse::from));
    }

    @Transactional
    public ProductResponse restock(Long id, int quantity) {
        Product product = products.findAllForUpdate(List.of(id)).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
        product.restock(quantity);
        return ProductResponse.from(product);
    }
}
