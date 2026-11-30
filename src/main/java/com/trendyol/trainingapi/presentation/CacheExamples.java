package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.DemoProduct;
import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import org.hibernate.SessionFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import java.util.Map;

/** Measurement driver: two real service calls, each with its own @Transactional boundary. */
@Service @Profile("demo") @RequiredArgsConstructor
public class CacheExamples {
    private final EntityManagerFactory factory;
    private final ProductReadService reader;
    private final DemoFixtureIds ids;
    public Object secondLevelCache() {
        var id = ids.getProductId();
        factory.getCache().evict(DemoProduct.class, id); // Cold-cache setup for a repeatable demo only.
        var statistics = factory.unwrap(SessionFactory.class).getStatistics();
        long hitsBefore = statistics.getSecondLevelCacheHitCount();
        var first = reader.productDetails(id);
        var second = reader.productDetails(id);
        return Map.of("first", first, "second", second, "secondLevelCacheHits", statistics.getSecondLevelCacheHitCount() - hitsBefore,
                "provider", "Hibernate JCache + Caffeine", "queryCacheEnabled", false);
    }
    public Object evictBeforeEveryRead() {
        var statistics = factory.unwrap(SessionFactory.class).getStatistics();
        long hitsBefore = statistics.getSecondLevelCacheHitCount();
        var first = reader.productDetailsWithForcedRefresh(ids.getProductId());
        var second = reader.productDetailsWithForcedRefresh(ids.getProductId());
        return Map.of("first", first, "second", second, "secondLevelCacheHits", statistics.getSecondLevelCacheHitCount() - hitsBefore);
    }
}
