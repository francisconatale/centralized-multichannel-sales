package com.hub.multicanal.model.canonical;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
    name = "variant_option_values",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_variant_option_value", columnNames = {"variant_id", "product_option_id"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VariantOptionValue {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private Variant variant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_option_id", nullable = false)
    private ProductOption productOption;

    @Column(name = "option_value", nullable = false)
    private String value;

    public VariantOptionValue(Variant variant, ProductOption productOption, String value) {
        if (variant == null || productOption == null) {
            throw new IllegalArgumentException("Variant and ProductOption are required");
        }
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Option value is required");
        }
        if (variant.getProduct() != productOption.getProduct()
                && !Objects.equals(variant.getProduct().getId(), productOption.getProduct().getId())) {
            throw new IllegalArgumentException("Variant and ProductOption must belong to the same product");
        }
        this.product = variant.getProduct();
        this.variant = variant;
        this.productOption = productOption;
        this.value = value;
    }
}
