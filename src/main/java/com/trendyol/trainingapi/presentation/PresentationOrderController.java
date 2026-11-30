package com.trendyol.trainingapi.presentation;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

/** Actual HTTP use cases with OSIV disabled. The web layer receives DTOs from the service. */
@RestController @Profile("demo") @RequestMapping("/api/presentation/orders") @RequiredArgsConstructor
public class PresentationOrderController {
    private final FetchExamples orders;
    private final PitfallExamples incorrectOrders;
    @GetMapping("/{id}")
    public OrderCard orderDetail(@PathVariable Long id) { return orders.orderDetail(id); }
    @GetMapping("/{id}/with-items")
    public OrderCard orderDetailWithItems(@PathVariable Long id) { return orders.orderDetailWithFetchPlan(id); }
    @GetMapping("/{id}/without-transaction")
    public OrderCard incorrectOrderDetail(@PathVariable Long id) { return incorrectOrders.orderDetailWithoutTransaction(id); }
    @GetMapping
    public OrderListResult orderList() { return orders.orderListWithItems(); }
}
