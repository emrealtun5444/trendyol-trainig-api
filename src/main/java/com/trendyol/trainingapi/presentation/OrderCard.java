package com.trendyol.trainingapi.presentation;

import com.trendyol.trainingapi.presentation.model.DemoItem;
import com.trendyol.trainingapi.presentation.model.DemoOrder;
import java.util.Comparator;
import java.util.List;

/** API response: entity associations are mapped while the service transaction is active. */
public record OrderCard(Long id, String status, List<Line> items) {
    public record Line(Long id, String productName, int quantity) {}
    public static OrderCard from(DemoOrder order) {
        return of(order.getId(), order.getStatus(), order.getItems());
    }
    public static OrderCard of(Long id, String status, List<DemoItem> items) {
        var lines = items.stream().sorted(Comparator.comparing(DemoItem::getId))
                .map(item -> new Line(item.getId(), item.getName(), item.getQuantity())).toList();
        return new OrderCard(id, status, lines);
    }
}
