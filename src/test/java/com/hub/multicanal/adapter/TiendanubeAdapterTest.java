package com.hub.multicanal.adapter;

import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.ProductImage;
import com.hub.multicanal.model.canonical.Variant;
import com.hub.multicanal.model.canonical.Warehouse;
import com.hub.multicanal.model.channels.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TiendanubeAdapterTest {

    private MockRestServiceServer mockServer;
    private TiendanubeAdapter adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        adapter = new TiendanubeAdapter(builder);
    }

    @Test
    void shouldSendStockUpdateToTiendanube() {
        ConnectedStore store = ConnectedStore.tiendanube("12345", "tn-token");
        Warehouse wh = new Warehouse("Principal", true);
        ConnectedWarehouse cwh = ConnectedWarehouse.tiendanube(store, wh, "loc-1");
        Product product = Product.create("Remera");
        Variant variant = Variant.create(product, "REM-1", new BigDecimal("1000"));
        PublishedProduct pp = PublishedProduct.tiendanube(store, product, "999");
        PublishedVariant pv = PublishedVariant.linked(pp, variant, "888", "REM-1");

        mockServer.expect(requestTo("https://api.tiendanube.com/2025-03/12345/products/999/variants/888"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(header("Authorization", "Bearer tn-token"))
                .andExpect(header("User-Agent", "HubMulticanal/1.0"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.stock").value(15))
                .andRespond(withSuccess());

        adapter.updateStock(store, cwh, pp, pv, 15);
        mockServer.verify();
    }

    @Test
    void shouldSendNullStockWhenTrackStockIsFalse() {
        ConnectedStore store = ConnectedStore.tiendanube("12345", "tn-token");
        Warehouse wh = new Warehouse("Principal", true);
        ConnectedWarehouse cwh = ConnectedWarehouse.tiendanube(store, wh, "loc-1");
        Product product = Product.create("Curso Digital");
        Variant variant = Variant.untracked(product, "CUR-1", new BigDecimal("5000"));
        PublishedProduct pp = PublishedProduct.tiendanube(store, product, "999");
        PublishedVariant pv = PublishedVariant.linked(pp, variant, "888", "CUR-1");

        mockServer.expect(requestTo("https://api.tiendanube.com/2025-03/12345/products/999/variants/888"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.stock").doesNotExist())
                .andRespond(withSuccess());

        adapter.updateStock(store, cwh, pp, pv, 10);
        mockServer.verify();
    }

    @Test
    void shouldPublishSingleProductEvenWhenVariantsHaveDifferentPrices() {
        ConnectedStore store = ConnectedStore.tiendanube("12345", "tn-token");
        Product product = Product.create("Remera");
        Variant v1 = Variant.create(product, "REM-S", new BigDecimal("15000"));
        Variant v2 = Variant.create(product, "REM-XXL", new BigDecimal("18000"));

        mockServer.expect(requestTo("https://api.tiendanube.com/2025-03/12345/products"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.variants.length()").value(2))
                .andRespond(withSuccess("{\"id\": 987654}", MediaType.APPLICATION_JSON));

        List<PublishedProduct> result = adapter.publishProduct(store, product, List.of(v1, v2), "");

        mockServer.verify();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getExternalProductId()).isEqualTo("987654");
    }

    @Test
    void shouldUpdatePauseAndSyncImagesInTiendanube() {
        ConnectedStore store = ConnectedStore.tiendanube("12345", "tn-token");
        Product product = Product.create("Remera Editada");
        PublishedProduct pp = PublishedProduct.tiendanube(store, product, "987654");
        ProductImage img = new ProductImage(product, null, "https://cdn.hub.com/img1.jpg", 1, "Remera");

        mockServer.expect(requestTo("https://api.tiendanube.com/2025-03/12345/products/987654"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.name.es").value("Remera Editada"))
                .andRespond(withSuccess());

        mockServer.expect(requestTo("https://api.tiendanube.com/2025-03/12345/products/987654"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.published").value(false))
                .andRespond(withSuccess());

        mockServer.expect(requestTo("https://api.tiendanube.com/2025-03/12345/products/987654/images"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.src").value("https://cdn.hub.com/img1.jpg"))
                .andRespond(withSuccess("{\"id\": 555}", MediaType.APPLICATION_JSON));

        adapter.updateProduct(store, pp, product);
        adapter.pauseProduct(store, pp);
        List<PublishedImage> synced = adapter.syncImages(store, pp, List.of(img));

        mockServer.verify();
        assertThat(synced).hasSize(1);
        assertThat(synced.get(0).getExternalImageId()).isEqualTo("555");
    }
}
