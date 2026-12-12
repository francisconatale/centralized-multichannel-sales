package com.hub.multicanal.model.channels;

import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.Variant;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
    name = "published_variants",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_published_variant_pub_var", columnNames = {"published_product_id", "variant_id"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PublishedVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "published_product_id", nullable = false)
    private PublishedProduct publishedProduct;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private Variant variant;

    @Column(name = "external_variant_id")
    private String externalVariantId;

    @Column(name = "external_sku")
    private String externalSku;

    @Column(name = "size_grid_row_id")
    private String sizeGridRowId;

    @Column(name = "price_override", precision = 12, scale = 2)
    private BigDecimal priceOverride;

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_status", nullable = false)
    private SyncStatus syncStatus;

    public PublishedVariant(
            PublishedProduct publishedProduct,
            Variant variant,
            String externalVariantId,
            String externalSku,
            String sizeGridRowId,
            BigDecimal priceOverride,
            SyncStatus syncStatus) {
        if (publishedProduct == null || variant == null) {
            throw new IllegalArgumentException("PublishedProduct and Variant are required");
        }
        if (syncStatus == null) {
            throw new IllegalArgumentException("SyncStatus is required");
        }
        if (publishedProduct.getProduct() != variant.getProduct()
                && !Objects.equals(publishedProduct.getProduct().getId(), variant.getProduct().getId())) {
            throw new IllegalArgumentException("PublishedProduct and Variant must belong to the same product");
        }
        if (priceOverride != null && priceOverride.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Price override must be non-negative");
        }
        this.publishedProduct = publishedProduct;
        this.product = variant.getProduct();
        this.variant = variant;
        this.externalVariantId = externalVariantId;
        this.externalSku = externalSku;
        this.sizeGridRowId = sizeGridRowId;
        this.priceOverride = priceOverride;
        this.syncStatus = syncStatus;
    }

    public static PublishedVariant linked(
            PublishedProduct publishedProduct,
            Variant variant,
            String externalVariantId,
            String externalSku) {
        return new PublishedVariant(publishedProduct, variant, externalVariantId, externalSku, null, null, SyncStatus.LINKED);
    }
}
