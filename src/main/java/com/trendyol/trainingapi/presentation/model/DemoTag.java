package com.trendyol.trainingapi.presentation.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity @Table(name = "demo_tag") @Getter @NoArgsConstructor
public class DemoTag {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) private Long id;
    private String name;
    public DemoTag(String name) { this.name = name; }
}
