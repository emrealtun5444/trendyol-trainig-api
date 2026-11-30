package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.DemoProduct;
import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Profile("demo") @RequiredArgsConstructor
public class ProductReadService {
    private final DemoProductRepository products;
    private final EntityManagerFactory cache;
    public record ProductDetails(Long id, String name) {}
    @Transactional(readOnly = true)
    public ProductDetails productDetails(Long productId) {
        var product = products.findById(productId).orElseThrow();
        return new ProductDetails(product.getId(), product.getName());
    }
    @Transactional(readOnly = true)
    public ProductDetails productDetailsWithForcedRefresh(Long productId) {
        cache.getCache().evict(DemoProduct.class, productId); // Unnecessary invalidation on every request.
        var product = products.findById(productId).orElseThrow();
        return new ProductDetails(product.getId(), product.getName());
    }
}
