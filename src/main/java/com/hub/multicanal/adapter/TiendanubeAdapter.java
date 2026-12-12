package com.hub.multicanal.adapter;

import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.Variant;
import com.hub.multicanal.model.channels.Channel;
import com.hub.multicanal.model.channels.ConnectedStore;
import com.hub.multicanal.model.channels.ConnectedWarehouse;
import com.hub.multicanal.model.channels.PublishedProduct;
import com.hub.multicanal.model.channels.PublishedVariant;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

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
    public List<PublishedProduct> publishProduct(
            ConnectedStore store,
            Product product,
            List<Variant> variants,
            String categoryId) {
        if (variants == null || variants.isEmpty()) {
            throw new IllegalArgumentException("At least one variant is required");
        }
        Map<String, Object> body = Map.of(
                "name", Map.of("es", product.getTitle()),
                "variants", variants.stream()
                        .map(v -> Map.of("sku", v.getSku(), "price", v.getPrice().toPlainString()))
                        .toList()
        );

        Map<?, ?> response = restClient.post()
                .uri("/{storeId}/products", store.getExternalUserId())
                .header("Authorization", "Bearer " + store.getAccessToken())
                .header("User-Agent", "HubMulticanal/1.0")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        String externalProductId = String.valueOf(response.get("id"));
        return List.of(PublishedProduct.tiendanube(store, product, externalProductId));
    }

    @Override
    public void updateStock(
            ConnectedStore store,
            ConnectedWarehouse warehouse,
            PublishedProduct publishedProduct,
            PublishedVariant publishedVariant,
            int quantity) {
        Integer effectiveStock = publishedVariant.getVariant().isTrackStock() ? quantity : null;

        Map<String, Object> body = new HashMap<>();
        body.put("stock", effectiveStock);

        restClient.put()
                .uri("/{storeId}/products/{productId}/variants/{variantId}",
                        store.getExternalUserId(),
                        publishedProduct.getExternalProductId(),
                        publishedVariant.getExternalVariantId())
                .header("Authorization", "Bearer " + store.getAccessToken())
                .header("User-Agent", "HubMulticanal/1.0")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }
}
