package com.hub.multicanal.adapter.dto;

import java.util.List;
import java.util.Map;

public final class TiendanubeDtos {

    private TiendanubeDtos() {
    }

    public record CreateProductRequest(Map<String, String> name, List<VariantPayload> variants) {
        public record VariantPayload(String sku, String price) {
        }
    }

    public record UpdateProductRequest(Map<String, String> name, Map<String, String> description) {
    }

    public record PublishStatusRequest(boolean published) {
    }

    public record StockUpdateRequest(Integer stock) {
    }

    public record ImageRequest(String src, int position) {
    }

    public record ProductResponse(Long id, List<VariantResponse> variants) {
        public record VariantResponse(Long id, String sku) {
        }
    }

    public record ImageResponse(Long id) {
    }
}
