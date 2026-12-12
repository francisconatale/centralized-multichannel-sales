package com.hub.multicanal.adapter.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

public final class MercadoLibreDtos {

    private MercadoLibreDtos() {
    }

    public record CreateItemRequest(
            String title,
            @JsonProperty("category_id") String categoryId,
            BigDecimal price,
            List<VariationPayload> variations) {
        public record VariationPayload(
                BigDecimal price,
                @JsonProperty("seller_custom_field") String sellerCustomField) {
        }
    }

    public record ItemResponse(
            String id,
            @JsonProperty("user_product_id") String userProductId,
            String permalink,
            List<VariationResponse> variations) {
        public record VariationResponse(Long id) {
        }
    }

    public record UpdateTitleRequest(String title) {
    }

    public record UpdateStatusRequest(String status) {
    }

    public record PicturesRequest(List<PictureSource> pictures) {
        public record PictureSource(String source) {
        }
    }

    public record StockUpdateRequest(int quantity) {
    }
}
