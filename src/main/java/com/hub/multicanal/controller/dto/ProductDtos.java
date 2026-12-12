package com.hub.multicanal.controller.dto;

import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.Variant;
import com.hub.multicanal.model.channels.PublishedProduct;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ProductDtos {

    private ProductDtos() {
    }

    public record CreateProductRequest(
            @NotBlank(message = "Title is required") @Size(max = 255) String title,
            @Size(max = 5000) String description,
            @Size(max = 120) String brand,
            Map<String, Object> attributes,
            @NotEmpty(message = "At least one variant is required") List<@Valid CreateVariantRequest> variants) {
        public CreateProductRequest {
            description = description != null ? description : "";
            brand = brand != null ? brand : "";
            attributes = attributes != null ? attributes : Map.of();
        }
    }

    public record CreateVariantRequest(
            @NotBlank(message = "SKU is required") @Size(max = 64) String sku,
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

    public record PublishProductsRequest(
            @NotEmpty(message = "At least one target store is required") List<@Valid PublishProductRequest> targets) {
    }

    public record PublishProductRequest(
            @NotNull(message = "ConnectedStore ID is required") UUID connectedStoreId,
            @Size(max = 64) String categoryId) {
        public PublishProductRequest {
            categoryId = categoryId != null ? categoryId : "";
        }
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
