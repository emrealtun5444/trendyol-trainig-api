package com.trendyol.trainingapi.presentation.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;

@Entity @Table(name = "demo_audit") @NoArgsConstructor
public class DemoAudit {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) private Long id;
    private String label;
    public DemoAudit(String label) { this.label = label; }
}
