package com.hub.multicanal.model.canonical;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    private String brand;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> attributes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Product(String title, String description, String brand, Map<String, Object> attributes) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Product title is required");
        }
        this.title = title;
        this.description = description;
        this.brand = brand;
        this.attributes = attributes != null ? attributes : Map.of();
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static Product create(String title) {
        return new Product(title, "", "", Map.of());
    }

    public void updateDetails(String title, String description, String brand, Map<String, Object> attributes) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Product title is required");
        }
        this.title = title;
        this.description = description;
        this.brand = brand;
        this.attributes = attributes;
        this.updatedAt = Instant.now();
    }
}
