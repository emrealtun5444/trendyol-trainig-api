package com.trendyol.trainingapi.presentation.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity @Table(name = "demo_item") @Getter @NoArgsConstructor
public class DemoItem {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "order_id")
    private DemoOrder order;
    private String name;
    private int quantity;
    public DemoItem(DemoOrder order, String name, int quantity) {
        this.order = order; this.name = name; this.quantity = quantity;
    }
}
