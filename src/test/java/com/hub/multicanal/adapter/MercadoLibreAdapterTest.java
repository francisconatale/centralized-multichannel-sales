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
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class MercadoLibreAdapterTest {

    private MockRestServiceServer mockServer;
    private MercadoLibreAdapter adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        adapter = new MercadoLibreAdapter(builder);
    }

    @Test
    void shouldSendDistributedStockWithXVersionHeader() {
        ConnectedStore store = ConnectedStore.mercadolibre("468424", "ml-token", "ml-refresh", Instant.now().plusSeconds(3600));
        Warehouse wh = new Warehouse("Principal", true);
        ConnectedWarehouse cwh = ConnectedWarehouse.mercadolibre(store, wh, "node-1", WarehouseType.SELLING_ADDRESS, false, 42L);
        Product product = Product.create("Remera");
        Variant variant = Variant.create(product, "REM-1", new BigDecimal("1000"));
        PublishedProduct pp = PublishedProduct.mercadolibre(store, product, "MLA123", "MLA31447", "UP-999");
        PublishedVariant pv = PublishedVariant.linked(pp, variant, "VAR-1", "REM-1");

        mockServer.expect(requestTo("https://api.mercadolibre.com/user-products/UP-999/stock/type/selling_address"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(header("Authorization", "Bearer ml-token"))
                .andExpect(header("x-version", "42"))
                .andExpect(jsonPath("$.quantity").value(12))
                .andRespond(withSuccess());

        adapter.updateStock(store, cwh, pp, pv, 12);
        mockServer.verify();
    }

    @Test
    void shouldSend999WhenTrackStockIsFalse() {
        ConnectedStore store = ConnectedStore.mercadolibre("468424", "ml-token", "ml-refresh", Instant.now().plusSeconds(3600));
        Warehouse wh = new Warehouse("Principal", true);
        ConnectedWarehouse cwh = ConnectedWarehouse.mercadolibre(store, wh, "node-1", WarehouseType.SELLING_ADDRESS, false, 7L);
        Product product = Product.create("Curso");
        Variant variant = Variant.untracked(product, "CUR-1", new BigDecimal("5000"));
        PublishedProduct pp = PublishedProduct.mercadolibre(store, product, "MLA123", "MLA31447", "UP-999");
        PublishedVariant pv = PublishedVariant.linked(pp, variant, "", "CUR-1");

        mockServer.expect(requestTo("https://api.mercadolibre.com/user-products/UP-999/stock/type/selling_address"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.quantity").value(999))
                .andRespond(withSuccess());

        adapter.updateStock(store, cwh, pp, pv, 5);
        mockServer.verify();
    }

    @Test
    void shouldRejectReadOnlyFullWarehouse() {
        ConnectedStore store = ConnectedStore.mercadolibre("468424", "ml-token", "ml-refresh", Instant.now().plusSeconds(3600));
        Warehouse wh = new Warehouse("Full ML", false);
        ConnectedWarehouse cwh = ConnectedWarehouse.mercadolibre(store, wh, "full-1", WarehouseType.MELI_FACILITY, true, 1L);
        Product product = Product.create("Remera");
        Variant variant = Variant.create(product, "REM-1", new BigDecimal("1000"));
        PublishedProduct pp = PublishedProduct.mercadolibre(store, product, "MLA123", "MLA31447", "UP-999");
        PublishedVariant pv = PublishedVariant.linked(pp, variant, "VAR-1", "REM-1");

        assertThatThrownBy(() -> adapter.updateStock(store, cwh, pp, pv, 5))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldSplitIntoMultiplePublishedProductsWhenVariantsHaveDifferentPrices() {
        ConnectedStore store = ConnectedStore.mercadolibre("468424", "ml-token", "ml-refresh", Instant.now().plusSeconds(3600));
        Product product = Product.create("Remera");
        Variant vS = Variant.create(product, "REM-S", new BigDecimal("15000"));
        Variant vM = Variant.create(product, "REM-M", new BigDecimal("15000"));
        Variant vXXL = Variant.create(product, "REM-XXL", new BigDecimal("18000"));

        mockServer.expect(requestTo("https://api.mercadolibre.com/items"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.price").value(15000))
                .andExpect(jsonPath("$.variations.length()").value(2))
                .andRespond(withSuccess("{\"id\": \"MLA111\", \"user_product_id\": \"UP111\"}", MediaType.APPLICATION_JSON));

        mockServer.expect(requestTo("https://api.mercadolibre.com/items"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.price").value(18000))
                .andExpect(jsonPath("$.variations.length()").value(1))
                .andRespond(withSuccess("{\"id\": \"MLA222\", \"user_product_id\": \"UP222\"}", MediaType.APPLICATION_JSON));

        List<PublishedProduct> result = adapter.publishProduct(store, product, List.of(vS, vM, vXXL), "MLA31447");

        mockServer.verify();
        assertThat(result).hasSize(2);
        assertThat(result).extracting(PublishedProduct::getExternalProductId)
                .containsExactly("MLA111", "MLA222");
    }

    @Test
    void shouldUpdatePauseAndSyncImagesInMercadoLibre() {
        ConnectedStore store = ConnectedStore.mercadolibre("468424", "ml-token", "ml-refresh", Instant.now().plusSeconds(3600));
        Product product = Product.create("Remera Editada");
        PublishedProduct pp = PublishedProduct.mercadolibre(store, product, "MLA111", "MLA31447", "UP111");
        ProductImage img = new ProductImage(product, null, "https://cdn.hub.com/img1.jpg", 1, "Remera");

        mockServer.expect(requestTo("https://api.mercadolibre.com/items/MLA111"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.title").value("Remera Editada"))
                .andRespond(withSuccess());

        mockServer.expect(requestTo("https://api.mercadolibre.com/items/MLA111"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.status").value("paused"))
                .andRespond(withSuccess());

        mockServer.expect(requestTo("https://api.mercadolibre.com/items/MLA111"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.pictures[0].source").value("https://cdn.hub.com/img1.jpg"))
                .andRespond(withSuccess());

        adapter.updateProduct(store, pp, product);
        adapter.pauseProduct(store, pp);
        List<PublishedImage> synced = adapter.syncImages(store, pp, List.of(img));

        mockServer.verify();
        assertThat(synced).hasSize(1);
    }
}
