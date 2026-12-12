package com.hub.multicanal.controller.dto;

import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.Variant;
import com.hub.multicanal.model.channels.PublishedProduct;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ProductDtos {

    private ProductDtos() {
    }

    public record CreateProductRequest(
            @NotBlank(message = "Title is required") String title,
            String description,
            String brand,
            Map<String, Object> attributes,
            @NotEmpty(message = "At least one variant is required") List<@Valid CreateVariantRequest> variants) {
    }

    public record CreateVariantRequest(
            @NotBlank(message = "SKU is required") String sku,
            @NotNull(message = "Price is required") @Positive(message = "Price must be positive") BigDecimal price) {
    }

    public record ProductResponse(
            UUID id,
            String title,
            String brand,
            List<VariantResponse> variants) {
        public static ProductResponse from(Product product, List<Variant> variants) {
            return new ProductResponse(
                    product.getId(),
                    product.getTitle(),
                    product.getBrand(),
                    variants.stream().map(VariantResponse::from).toList());
        }
    }

    public record VariantResponse(UUID id, String sku, BigDecimal price) {
        public static VariantResponse from(Variant variant) {
            return new VariantResponse(variant.getId(), variant.getSku(), variant.getPrice());
        }
    }

    public record PublishProductRequest(
            @NotNull(message = "ConnectedStore ID is required") UUID connectedStoreId,
            String categoryId) {
    }

    public record PublishedProductResponse(
            UUID id,
            UUID connectedStoreId,
            String externalProductId,
            String categoryId) {
        public static PublishedProductResponse from(PublishedProduct publishedProduct) {
            return new PublishedProductResponse(
                    publishedProduct.getId(),
                    publishedProduct.getConnectedStore().getId(),
                    publishedProduct.getExternalProductId(),
                    publishedProduct.getCategoryId());
        }
    }
}
