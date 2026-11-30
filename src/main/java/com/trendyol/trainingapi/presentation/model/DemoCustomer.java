package com.trendyol.trainingapi.presentation.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "demo_customer")
@Getter
@NoArgsConstructor
public class DemoCustomer {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) private Long id;
    private String name;
    private String email;
    public DemoCustomer(String name, String email) { this.name = name; this.email = email; }
    public void rename(String name) { this.name = name; }
}
