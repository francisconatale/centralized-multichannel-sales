package com.hub.multicanal.model.channels;

import com.hub.multicanal.model.canonical.Product;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;
import java.util.UUID;

@Entity
@Table(
    name = "published_products",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_published_product_store_ext", columnNames = {"connected_store_id", "external_product_id"}),
        @UniqueConstraint(name = "uk_published_product_id_product", columnNames = {"id", "product_id"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PublishedProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "connected_store_id", nullable = false)
    private ConnectedStore connectedStore;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "external_product_id", nullable = false)
    private String externalProductId;

    @Column(name = "category_id")
    private String categoryId;

    @Column(name = "size_grid_id")
    private String sizeGridId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "external_categories", columnDefinition = "jsonb")
    private List<Long> externalCategories;

    @Column(name = "user_product_id")
    private String userProductId;

    public PublishedProduct(
            ConnectedStore connectedStore,
            Product product,
            String externalProductId,
            String categoryId,
            String sizeGridId,
            List<Long> externalCategories,
            String userProductId) {
        if (connectedStore == null || product == null) {
            throw new IllegalArgumentException("ConnectedStore and Product are required");
        }
        if (externalProductId == null || externalProductId.isBlank()) {
            throw new IllegalArgumentException("External product ID is required");
        }
        this.connectedStore = connectedStore;
        this.product = product;
        this.externalProductId = externalProductId;
        this.categoryId = categoryId;
        this.sizeGridId = sizeGridId;
        this.externalCategories = externalCategories;
        this.userProductId = userProductId;
    }

    public static PublishedProduct tiendanube(ConnectedStore store, Product product, String externalProductId) {
        return new PublishedProduct(store, product, externalProductId, null, null, List.of(), null);
    }

    public static PublishedProduct mercadolibre(
            ConnectedStore store,
            Product product,
            String externalProductId,
            String categoryId,
            String userProductId) {
        return new PublishedProduct(store, product, externalProductId, categoryId, null, List.of(), userProductId);
    }
}
