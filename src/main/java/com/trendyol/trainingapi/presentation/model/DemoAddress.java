package com.trendyol.trainingapi.presentation.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity @Table(name = "demo_address") @Getter @NoArgsConstructor
public class DemoAddress {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) private Long id;
    private String city;
    public DemoAddress(String city) { this.city = city; }
}
