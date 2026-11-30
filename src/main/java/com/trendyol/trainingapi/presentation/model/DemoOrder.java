package com.trendyol.trainingapi.presentation.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "demo_order", indexes = @Index(name = "idx_demo_customer_status", columnList = "customer_id,status"))
@Getter @NoArgsConstructor
public class DemoOrder {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) private Long id;
    private String status;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private DemoCustomer customer;
    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "address_id")
    private DemoAddress address;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @Fetch(FetchMode.SELECT)
    private List<DemoItem> items = new ArrayList<>();
    // Shared tags must survive deletion of an order: deliberately no CascadeType.REMOVE.
    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(name = "demo_order_tag", joinColumns = @JoinColumn(name = "order_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<DemoTag> tags = new LinkedHashSet<>();
    public DemoOrder(DemoCustomer customer, String status, String city) {
        this.customer = customer; this.status = status; this.address = new DemoAddress(city);
    }
    public void addItem(String name, int quantity) {
        items.add(new DemoItem(this, name, quantity));
    }
    public void changeStatus(String status) { this.status = status; }
}
