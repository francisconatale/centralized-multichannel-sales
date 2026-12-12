package com.hub.multicanal.adapter;

import com.hub.multicanal.adapter.dto.TiendanubeDtos.CreateProductRequest;
import com.hub.multicanal.adapter.dto.TiendanubeDtos.ImageRequest;
import com.hub.multicanal.adapter.dto.TiendanubeDtos.ImageResponse;
import com.hub.multicanal.adapter.dto.TiendanubeDtos.ProductResponse;
import com.hub.multicanal.adapter.dto.TiendanubeDtos.PublishStatusRequest;
import com.hub.multicanal.adapter.dto.TiendanubeDtos.StockUpdateRequest;
import com.hub.multicanal.adapter.dto.TiendanubeDtos.UpdateProductRequest;
import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.ProductImage;
import com.hub.multicanal.model.canonical.Variant;
import com.hub.multicanal.model.channels.Channel;
import com.hub.multicanal.model.channels.ConnectedStore;
import com.hub.multicanal.model.channels.ConnectedWarehouse;
import com.hub.multicanal.model.channels.PublishedImage;
import com.hub.multicanal.model.channels.PublishedProduct;
import com.hub.multicanal.model.channels.PublishedVariant;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class TiendanubeAdapter implements ChannelAdapter {

    private static final String BASE_URL = "https://api.tiendanube.com/2025-03";
    private final RestClient restClient;

    public TiendanubeAdapter(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.baseUrl(BASE_URL).build();
    }

    @Override
    public Channel supports() {
        return Channel.TIENDANUBE;
    }

    @Override
    public List<PublishResult> publishProduct(
            ConnectedStore store,
            Product product,
            List<Variant> variants,
            String categoryId) {
        if (variants == null || variants.isEmpty()) {
            throw new IllegalArgumentException("At least one variant is required");
        }
        CreateProductRequest request = new CreateProductRequest(
                Map.of("es", product.getTitle()),
                variants.stream()
                        .map(variant -> new CreateProductRequest.VariantPayload(
                                variant.getSku(),
                                variant.getPrice().toPlainString()))
                        .toList());

        ProductResponse response = restClient.post()
                .uri("/{storeId}/products", store.getExternalUserId())
                .header("Authorization", "Bearer " + store.getAccessToken())
                .header("User-Agent", "HubMulticanal/1.0")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(ProductResponse.class);

        PublishedProduct publishedProduct = PublishedProduct.tiendanube(store, product, String.valueOf(response.id()));
        List<PublishedVariant> publishedVariants = new ArrayList<>();
        List<ProductResponse.VariantResponse> remoteVariants = response.variants() != null ? response.variants() : List.of();
        for (int i = 0; i < variants.size() && i < remoteVariants.size(); i++) {
            Variant local = variants.get(i);
            ProductResponse.VariantResponse remote = remoteVariants.get(i);
            publishedVariants.add(PublishedVariant.linked(
                    publishedProduct,
                    local,
                    String.valueOf(remote.id()),
                    local.getSku()));
        }
        return List.of(new PublishResult(publishedProduct, publishedVariants));
    }

    @Override
    public void updateProduct(ConnectedStore store, PublishedProduct publishedProduct, Product product) {
        UpdateProductRequest request = new UpdateProductRequest(
                Map.of("es", product.getTitle()),
                Map.of("es", product.getDescription()));

        restClient.put()
                .uri("/{storeId}/products/{productId}",
                        store.getExternalUserId(),
                        publishedProduct.getExternalProductId())
                .header("Authorization", "Bearer " + store.getAccessToken())
                .header("User-Agent", "HubMulticanal/1.0")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }

    @Override
    public void pauseProduct(ConnectedStore store, PublishedProduct publishedProduct) {
        restClient.put()
                .uri("/{storeId}/products/{productId}",
                        store.getExternalUserId(),
                        publishedProduct.getExternalProductId())
                .header("Authorization", "Bearer " + store.getAccessToken())
                .header("User-Agent", "HubMulticanal/1.0")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new PublishStatusRequest(false))
                .retrieve()
                .toBodilessEntity();
    }

    @Override
    public List<PublishedImage> syncImages(
            ConnectedStore store,
            PublishedProduct publishedProduct,
            List<ProductImage> images) {
        List<PublishedImage> synced = new ArrayList<>();
        for (ProductImage image : images) {
            ImageResponse response = restClient.post()
                    .uri("/{storeId}/products/{productId}/images",
                            store.getExternalUserId(),
                            publishedProduct.getExternalProductId())
                    .header("Authorization", "Bearer " + store.getAccessToken())
                    .header("User-Agent", "HubMulticanal/1.0")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ImageRequest(image.getUrl(), image.getPosition()))
                    .retrieve()
                    .body(ImageResponse.class);
            synced.add(new PublishedImage(store, image, String.valueOf(response.id())));
        }
        return synced;
    }

    @Override
    public void updateStock(
            ConnectedStore store,
            ConnectedWarehouse warehouse,
            PublishedProduct publishedProduct,
            PublishedVariant publishedVariant,
            int quantity) {
        Integer effectiveStock = publishedVariant.getVariant().isTrackStock() ? quantity : null;

        restClient.put()
                .uri("/{storeId}/products/{productId}/variants/{variantId}",
                        store.getExternalUserId(),
                        publishedProduct.getExternalProductId(),
                        publishedVariant.getExternalVariantId())
                .header("Authorization", "Bearer " + store.getAccessToken())
                .header("User-Agent", "HubMulticanal/1.0")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new StockUpdateRequest(effectiveStock))
                .retrieve()
                .toBodilessEntity();
    }
}
