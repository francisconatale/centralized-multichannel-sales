package com.hub.multicanal.adapter;

import com.hub.multicanal.model.channels.Channel;
import com.hub.multicanal.model.channels.ConnectedStore;
import com.hub.multicanal.model.channels.ConnectedWarehouse;
import com.hub.multicanal.model.channels.PublishedProduct;
import com.hub.multicanal.model.channels.PublishedVariant;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class MercadoLibreAdapter implements ChannelAdapter {

    private static final String BASE_URL = "https://api.mercadolibre.com";
    private static final int UNTRACKED_STOCK_CAP = 999;

    private final RestClient restClient;

    public MercadoLibreAdapter(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.baseUrl(BASE_URL).build();
    }

    @Override
    public Channel supports() {
        return Channel.MERCADOLIBRE;
    }

    @Override
    public void updateStock(
            ConnectedStore store,
            ConnectedWarehouse warehouse,
            PublishedProduct publishedProduct,
            PublishedVariant publishedVariant,
            int quantity) {
        if (warehouse.isReadOnly()) {
            throw new IllegalStateException("Cannot update stock on read-only MercadoLibre Full warehouse");
        }
        if (publishedProduct.getUserProductId() == null || warehouse.getWarehouseType() == null) {
            throw new IllegalArgumentException("userProductId and warehouseType are required for distributed stock");
        }
        if (warehouse.getLastXVersion() == null) {
            throw new IllegalStateException("x-version header is required for MercadoLibre stock updates");
        }

        int effectiveQuantity = publishedVariant.getVariant().isTrackStock() ? quantity : UNTRACKED_STOCK_CAP;
        String locationType = warehouse.getWarehouseType().name().toLowerCase();

        restClient.put()
                .uri("/user-products/{userProductId}/stock/type/{locationType}",
                        publishedProduct.getUserProductId(),
                        locationType)
                .header("Authorization", "Bearer " + store.getAccessToken())
                .header("x-version", String.valueOf(warehouse.getLastXVersion()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("quantity", effectiveQuantity))
                .retrieve()
                .toBodilessEntity();
    }
}
