package com.trendyol.trainingapi.presentation;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;

/** Order read use cases: service transaction + repository fetch plan + DTO response. */
@Service @Profile("demo") @RequiredArgsConstructor
public class FetchExamples {
    private final DemoOrderRepository repository;
    private final BatchOrderRepository batches;
    private final SubselectOrderRepository subselects;
    private final EagerOrderRepository eagerOrders;
    private final JoinOrderRepository joinedOrders;

    @Transactional(readOnly = true)
    public OrderCard orderDetail(Long orderId) {
        var order = repository.findById(orderId).orElseThrow();
        // The order-detail DTO is fully mapped before this service transaction ends.
        return OrderCard.from(order);
    }
    @Transactional(readOnly = true)
    public List<OrderSummary> orderHeadersWithEagerMapping() {
        // Order-list headers don't need line items, but EAGER loads them anyway.
        return eagerOrders.findAllByOrderById().stream()
                .map(order -> new OrderSummary(order.getId(), order.getStatus())).toList();
    }
    @Transactional(readOnly = true)
    public OrderListResult orderListWithoutFetchPlan() {
        // A real order-list screen maps items inside a transaction, but this query has no fetch plan.
        var cards = repository.findAllByOrderById().stream()
                .map(OrderCard::from).toList();
        return OrderListResult.from(cards);
    }
    @Transactional(readOnly = true)
    public OrderListResult orderListWithBatch() {
        var cards = batches.findAllByOrderById().stream()
                .map(order -> OrderCard.of(order.getId(), order.getStatus(), order.getItems())).toList();
        return OrderListResult.from(cards);
    }
    @Transactional(readOnly = true)
    public OrderListResult orderListWithSubselect() {
        var cards = subselects.findAllByOrderById().stream()
                .map(order -> OrderCard.of(order.getId(), order.getStatus(), order.getItems())).toList();
        return OrderListResult.from(cards);
    }
    @Transactional(readOnly = true)
    public Map<String, Object> orderCustomerHeader(Long orderId) {
        var order = joinedOrders.findById(orderId).orElseThrow();
        return Map.of("orderId", order.getId(), "customer", order.getCustomer().getName());
    }
    @Transactional(readOnly = true)
    public OrderListResult orderListWithItems() {
        var cards = repository.findAllWithItems().stream()
                .map(OrderCard::from).toList();
        return OrderListResult.from(cards);
    }
    @Transactional(readOnly = true)
    public OrderListResult orderListUsingEntityGraph() {
        var cards = repository.findByStatusInOrderById(List.of("CREATED", "SHIPPED")).stream()
                .map(OrderCard::from).toList();
        return OrderListResult.from(cards);
    }
    @Transactional(readOnly = true)
    public OrderCard orderDetailWithFetchPlan(Long orderId) {
        var order = repository.findDetailWithItems(orderId).orElseThrow();
        return OrderCard.from(order);
    }
}
