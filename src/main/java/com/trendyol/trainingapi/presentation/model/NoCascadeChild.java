package com.trendyol.trainingapi.presentation.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity @Table(name = "pitfall_child") @Getter @NoArgsConstructor
public class NoCascadeChild {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) private Long id;
    private String name;
    public NoCascadeChild(String name) { this.name = name; }
    public void rename(String name) { this.name = name; }
}
