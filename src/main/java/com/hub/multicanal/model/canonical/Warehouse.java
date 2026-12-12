package com.hub.multicanal.model.canonical;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "warehouses")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Warehouse {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(name = "is_default", nullable = false)
    private boolean isDefault = false;

    public Warehouse(String name, boolean isDefault) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Warehouse name is required");
        }
        this.name = name;
        this.isDefault = isDefault;
    }
}
