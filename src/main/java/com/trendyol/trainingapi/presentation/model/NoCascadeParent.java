package com.trendyol.trainingapi.presentation.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.util.ArrayList;
import java.util.List;

/** Deliberately missing cascade and orphanRemoval, for the incorrect examples only. */
@Entity @Table(name = "pitfall_parent") @Getter @NoArgsConstructor
public class NoCascadeParent {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) private Long id;
    @OneToMany
    @JoinTable(name = "pitfall_parent_child", joinColumns = @JoinColumn(name = "parent_id"),
            inverseJoinColumns = @JoinColumn(name = "child_id"))
    private List<NoCascadeChild> children = new ArrayList<>();
}
