package com.trendyol.trainingapi.presentation;

import java.util.List;

public record OrderListResult(int orders, int items, List<OrderCard> content) {
    public static OrderListResult from(List<OrderCard> cards) {
        return new OrderListResult(cards.size(), cards.stream().mapToInt(card -> card.items().size()).sum(), cards);
    }
}
