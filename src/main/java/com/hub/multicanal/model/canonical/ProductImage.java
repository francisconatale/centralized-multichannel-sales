package com.hub.multicanal.model.canonical;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
    name = "product_images",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_product_image_position", columnNames = {"product_id", "position"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductImage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    private Variant variant;

    @Column(nullable = false)
    private String url;

    @Column(nullable = false)
    private Integer position;

    @Column(name = "alt_text")
    private String altText;

    public ProductImage(Product product, Variant variant, String url, Integer position, String altText) {
        if (product == null) {
            throw new IllegalArgumentException("Product is required");
        }
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("Image URL is required");
        }
        if (position == null || position <= 0) {
            throw new IllegalArgumentException("Image position must be positive");
        }
        if (variant != null
                && variant.getProduct() != product
                && !Objects.equals(variant.getProduct().getId(), product.getId())) {
            throw new IllegalArgumentException("Variant must belong to the same product");
        }
        this.product = product;
        this.variant = variant;
        this.url = url;
        this.position = position;
        this.altText = altText;
    }
}
