package com.hub.multicanal.model.channels;

import com.hub.multicanal.model.canonical.ProductImage;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(
    name = "published_images",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_published_image_store_img", columnNames = {"connected_store_id", "product_image_id"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PublishedImage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "connected_store_id", nullable = false)
    private ConnectedStore connectedStore;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_image_id", nullable = false)
    private ProductImage productImage;

    @Column(name = "external_image_id", nullable = false)
    private String externalImageId;

    public PublishedImage(ConnectedStore connectedStore, ProductImage productImage, String externalImageId) {
        if (connectedStore == null || productImage == null) {
            throw new IllegalArgumentException("ConnectedStore and ProductImage are required");
        }
        if (externalImageId == null || externalImageId.isBlank()) {
            throw new IllegalArgumentException("External image ID is required");
        }
        this.connectedStore = connectedStore;
        this.productImage = productImage;
        this.externalImageId = externalImageId;
    }
}
