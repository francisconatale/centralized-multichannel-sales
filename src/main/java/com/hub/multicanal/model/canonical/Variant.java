package com.hub.multicanal.model.canonical;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(
    name = "variants",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_variant_sku", columnNames = {"sku"}),
        @UniqueConstraint(name = "uk_variant_id_product", columnNames = {"id", "product_id"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Variant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, unique = true)
    private String sku;

    private String barcode;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "promotional_price", precision = 12, scale = 2)
    private BigDecimal promotionalPrice;

    @Column(name = "track_stock", nullable = false)
    private boolean trackStock = true;

    @Column(name = "weight_grams")
    private Integer weightGrams;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> dimensions;

    public Variant(
            Product product,
            String sku,
            String barcode,
            BigDecimal price,
            BigDecimal promotionalPrice,
            boolean trackStock,
            Integer weightGrams,
            Map<String, Object> dimensions) {
        if (product == null) {
            throw new IllegalArgumentException("Product is required");
        }
        if (sku == null || sku.isBlank()) {
            throw new IllegalArgumentException("SKU is required");
        }
        validatePrices(price, promotionalPrice);
        if (weightGrams != null && weightGrams <= 0) {
            throw new IllegalArgumentException("Weight must be positive");
        }
        this.product = product;
        this.sku = sku;
        this.barcode = barcode;
        this.price = price;
        this.promotionalPrice = promotionalPrice;
        this.trackStock = trackStock;
        this.weightGrams = weightGrams;
        this.dimensions = dimensions != null ? dimensions : Map.of();
    }

    public static Variant create(Product product, String sku, BigDecimal price) {
        return new Variant(product, sku, "", price, null, true, null, Map.of());
    }

    public static Variant untracked(Product product, String sku, BigDecimal price) {
        return new Variant(product, sku, "", price, null, false, null, Map.of());
    }

    public void updatePricing(BigDecimal price, BigDecimal promotionalPrice) {
        validatePrices(price, promotionalPrice);
        this.price = price;
        this.promotionalPrice = promotionalPrice;
    }

    private void validatePrices(BigDecimal price, BigDecimal promotionalPrice) {
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Price must be non-negative");
        }
        if (promotionalPrice != null && promotionalPrice.compareTo(price) >= 0) {
            throw new IllegalArgumentException("Promotional price must be lower than base price");
        }
    }
}
