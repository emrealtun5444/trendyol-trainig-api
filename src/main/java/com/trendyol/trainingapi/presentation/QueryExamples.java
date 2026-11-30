package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.DemoOrder;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;

@Service @Profile("demo") @RequiredArgsConstructor
public class QueryExamples {
    private final DemoOrderRepository repository;
    @Transactional(readOnly = true)
    public Object interfaceProjection() {
        return repository.findProjectedByStatusOrderById("CREATED").stream()
                .map(v -> new OrderSummary(v.getId(), v.getStatus())).toList();
    }
    @Transactional(readOnly = true)
    public Object recordProjection() { return repository.summaries(); }
    @Transactional(readOnly = true)
    public Object page() {
        var page = repository.findSummaryByStatus("CREATED", PageRequest.of(0, 2, Sort.by("id")));
        return Map.of("content", page.getContent(), "totalElements", page.getTotalElements(), "totalPages", page.getTotalPages());
    }
    @Transactional(readOnly = true)
    public Object slice() {
        var slice = repository.findSliceByStatus("CREATED", PageRequest.of(0, 2, Sort.by("id")));
        return Map.of("content", slice.getContent(), "hasNext", slice.hasNext());
    }
    @Transactional(readOnly = true)
    public Object collectionPage() {
        // Never paginate a collection fetch in memory: page parent IDs, then fetch their children.
        var ids = repository.pageIds(PageRequest.of(0, 2));
        var orders = repository.fetchItemsByIds(ids.getContent());
        return Map.of("ids", ids.getContent(), "totalElements", ids.getTotalElements(), "orders", orders.size(),
                "items", orders.stream().mapToInt(o -> o.getItems().size()).sum());
    }
    @Transactional(readOnly = true)
    public Object specification() {
        Specification<DemoOrder> created = (root, query, cb) -> cb.equal(root.get("status"), "CREATED");
        Specification<DemoOrder> customerEmail = (root, query, cb) -> cb.like(root.join("customer").get("email"), "customer%@example.com");
        return repository.findAll(created.and(customerEmail), Sort.by("id")).stream()
                .map(o -> new OrderSummary(o.getId(), o.getStatus())).toList();
    }
    @Transactional(readOnly = true)
    public Object nativeQuery() {
        return repository.statusTotals().stream().map(total -> Map.of("status", total.getStatus(), "orders", total.getTotal())).toList();
    }
}
