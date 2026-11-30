package com.trendyol.trainingapi.presentation.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

@Entity @Table(name = "demo_product") @Getter @NoArgsConstructor
@Cacheable @Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class DemoProduct {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) private Long id;
    private String name;
    public DemoProduct(String name) { this.name = name; }
}
