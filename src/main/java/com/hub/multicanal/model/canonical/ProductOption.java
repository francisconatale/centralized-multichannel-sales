package com.hub.multicanal.model.canonical;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(
    name = "product_options",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_product_option_id_product", columnNames = {"id", "product_id"}),
        @UniqueConstraint(name = "uk_product_option_name", columnNames = {"product_id", "name"}),
        @UniqueConstraint(name = "uk_product_option_position", columnNames = {"product_id", "position"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductOption {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Integer position;

    public ProductOption(Product product, String name, Integer position) {
        if (product == null) {
            throw new IllegalArgumentException("Product is required");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Option name is required");
        }
        if (position == null || position <= 0) {
            throw new IllegalArgumentException("Option position must be positive");
        }
        this.product = product;
        this.name = name;
        this.position = position;
    }
}
