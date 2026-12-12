package com.hub.multicanal.adapter;

import com.hub.multicanal.adapter.dto.MercadoLibreDtos.CreateItemRequest;
import com.hub.multicanal.adapter.dto.MercadoLibreDtos.ItemResponse;
import com.hub.multicanal.adapter.dto.MercadoLibreDtos.PicturesRequest;
import com.hub.multicanal.adapter.dto.MercadoLibreDtos.StockUpdateRequest;
import com.hub.multicanal.adapter.dto.MercadoLibreDtos.UpdateStatusRequest;
import com.hub.multicanal.adapter.dto.MercadoLibreDtos.UpdateTitleRequest;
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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
    public List<PublishResult> publishProduct(
            ConnectedStore store,
            Product product,
            List<Variant> variants,
            String categoryId) {
        if (variants == null || variants.isEmpty()) {
            throw new IllegalArgumentException("At least one variant is required");
        }
        Map<BigDecimal, List<Variant>> byPrice = variants.stream()
                .collect(Collectors.groupingBy(Variant::getPrice, LinkedHashMap::new, Collectors.toList()));

        List<PublishResult> results = new ArrayList<>();
        for (Map.Entry<BigDecimal, List<Variant>> entry : byPrice.entrySet()) {
            List<Variant> groupVariants = entry.getValue();
            CreateItemRequest request = new CreateItemRequest(
                    product.getTitle(),
                    categoryId,
                    entry.getKey(),
                    groupVariants.stream()
                            .map(variant -> new CreateItemRequest.VariationPayload(entry.getKey(), variant.getSku()))
                            .toList());

            ItemResponse response = restClient.post()
                    .uri("/items")
                    .header("Authorization", "Bearer " + store.getAccessToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(ItemResponse.class);

            String userProductId = response.userProductId() != null ? response.userProductId() : "";
            PublishedProduct publishedProduct = PublishedProduct.mercadolibre(
                    store, product, response.id(), categoryId, userProductId);

            List<PublishedVariant> publishedVariants = new ArrayList<>();
            List<ItemResponse.VariationResponse> remoteVariations =
                    response.variations() != null ? response.variations() : List.of();
            for (int i = 0; i < groupVariants.size(); i++) {
                Variant local = groupVariants.get(i);
                String externalVariantId = i < remoteVariations.size()
                        ? String.valueOf(remoteVariations.get(i).id())
                        : null;
                publishedVariants.add(PublishedVariant.linked(
                        publishedProduct, local, externalVariantId, local.getSku()));
            }
            results.add(new PublishResult(publishedProduct, publishedVariants));
        }
        return results;
    }

    @Override
    public void updateProduct(ConnectedStore store, PublishedProduct publishedProduct, Product product) {
        restClient.put()
                .uri("/items/{itemId}", publishedProduct.getExternalProductId())
                .header("Authorization", "Bearer " + store.getAccessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new UpdateTitleRequest(product.getTitle()))
                .retrieve()
                .toBodilessEntity();
    }

    @Override
    public void pauseProduct(ConnectedStore store, PublishedProduct publishedProduct) {
        restClient.put()
                .uri("/items/{itemId}", publishedProduct.getExternalProductId())
                .header("Authorization", "Bearer " + store.getAccessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new UpdateStatusRequest("paused"))
                .retrieve()
                .toBodilessEntity();
    }

    @Override
    public List<PublishedImage> syncImages(
            ConnectedStore store,
            PublishedProduct publishedProduct,
            List<ProductImage> images) {
        List<PicturesRequest.PictureSource> pictures = images.stream()
                .map(image -> new PicturesRequest.PictureSource(image.getUrl()))
                .toList();

        restClient.put()
                .uri("/items/{itemId}", publishedProduct.getExternalProductId())
                .header("Authorization", "Bearer " + store.getAccessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new PicturesRequest(pictures))
                .retrieve()
                .toBodilessEntity();

        return images.stream()
                .map(image -> new PublishedImage(store, image, image.getUrl()))
                .toList();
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
                .body(new StockUpdateRequest(effectiveQuantity))
                .retrieve()
                .toBodilessEntity();
    }
}
