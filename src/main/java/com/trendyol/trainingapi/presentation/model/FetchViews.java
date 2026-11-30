package com.trendyol.trainingapi.presentation.model;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.Immutable;
import java.util.List;

/** Read-only mappings over the SAME six orders; comparisons don't require editing annotations. */
public final class FetchViews {
    private FetchViews() {}
    @Entity(name = "BatchOrder") @Table(name = "demo_order") @Immutable @Getter
    public static class BatchOrder {
        @Id private Long id;
        private String status;
        @OneToMany @JoinColumn(name = "order_id", insertable = false, updatable = false)
        @BatchSize(size = 3) private List<DemoItem> items;
    }
    @Entity(name = "SubselectOrder") @Table(name = "demo_order") @Immutable @Getter
    public static class SubselectOrder {
        @Id private Long id;
        private String status;
        @OneToMany @JoinColumn(name = "order_id", insertable = false, updatable = false)
        @Fetch(FetchMode.SUBSELECT) private List<DemoItem> items;
    }
    @Entity(name = "EagerOrder") @Table(name = "demo_order") @Immutable @Getter
    public static class EagerOrder {
        @Id private Long id;
        private String status;
        @OneToMany(fetch = FetchType.EAGER)
        @JoinColumn(name = "order_id", insertable = false, updatable = false)
        @Fetch(FetchMode.SELECT) private List<DemoItem> items;
    }
    @Entity(name = "JoinOrder") @Table(name = "demo_order") @Immutable @Getter
    public static class JoinOrder {
        @Id private Long id;
        @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "customer_id", insertable = false, updatable = false)
        @Fetch(FetchMode.JOIN) private DemoCustomer customer;
    }
}
