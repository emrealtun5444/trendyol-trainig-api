package com.trendyol.trainingapi.presentation.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;

@Entity @Table(name = "demo_identity_row") @NoArgsConstructor
public class DemoIdentityRow {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String name;
    public DemoIdentityRow(String name) { this.name = name; }
}
