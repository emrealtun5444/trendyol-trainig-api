package com.trendyol.trainingapi.presentation.model;

import jakarta.persistence.*;
import java.time.Instant;

public final class InheritanceModels {
    private InheritanceModels() {}
    @MappedSuperclass
    public abstract static class Audited {
        public Instant createdAt = Instant.now();
        @PrePersist public void beforeInsert() { createdAt = Instant.now(); }
    }
    @Entity(name = "SinglePayment") @Table(name = "demo_single_payment")
    @Inheritance(strategy = InheritanceType.SINGLE_TABLE) @DiscriminatorColumn(name = "payment_type")
    public static class SinglePayment extends Audited {
        @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) public Long id;
        public int amount;
    }
    @Entity(name = "SingleCardPayment") @DiscriminatorValue("CARD")
    public static class SingleCardPayment extends SinglePayment { public String cardLastFour; }
    @Entity(name = "JoinedPayment") @Table(name = "demo_joined_payment")
    @Inheritance(strategy = InheritanceType.JOINED)
    public static class JoinedPayment extends Audited {
        @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) public Long id;
        public int amount;
    }
    @Entity(name = "JoinedCardPayment") @Table(name = "demo_joined_card")
    public static class JoinedCardPayment extends JoinedPayment { public String cardLastFour; }
    @Entity(name = "TablePayment") @Table(name = "demo_table_payment")
    @Inheritance(strategy = InheritanceType.TABLE_PER_CLASS)
    public static class TablePayment extends Audited {
        @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) public Long id;
        public int amount;
    }
    @Entity(name = "TableCardPayment") @Table(name = "demo_table_card")
    public static class TableCardPayment extends TablePayment { public String cardLastFour; }
}
