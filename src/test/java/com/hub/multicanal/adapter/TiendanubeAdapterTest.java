package com.hub.multicanal.adapter;

import com.hub.multicanal.model.canonical.Product;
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
        ConnectedStore store = new ConnectedStore(Channel.TIENDANUBE, "12345", "tn-token", null, null);
        Warehouse wh = new Warehouse("Principal", true);
        ConnectedWarehouse cwh = new ConnectedWarehouse(store, wh, "loc-1", null, false, null);
        Product product = new Product("Remera", null, null, null);
        Variant variant = new Variant(product, "REM-1", null, new BigDecimal("1000"), null, true, null, null);
        PublishedProduct pp = new PublishedProduct(store, product, "999", null, null, null, null);
        PublishedVariant pv = new PublishedVariant(pp, variant, "888", "REM-1", null, null, SyncStatus.LINKED);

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
        ConnectedStore store = new ConnectedStore(Channel.TIENDANUBE, "12345", "tn-token", null, null);
        Warehouse wh = new Warehouse("Principal", true);
        ConnectedWarehouse cwh = new ConnectedWarehouse(store, wh, "loc-1", null, false, null);
        Product product = new Product("Curso Digital", null, null, null);
        Variant variant = new Variant(product, "CUR-1", null, new BigDecimal("5000"), null, false, null, null);
        PublishedProduct pp = new PublishedProduct(store, product, "999", null, null, null, null);
        PublishedVariant pv = new PublishedVariant(pp, variant, "888", "CUR-1", null, null, SyncStatus.LINKED);

        mockServer.expect(requestTo("https://api.tiendanube.com/2025-03/12345/products/999/variants/888"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.stock").doesNotExist())
                .andRespond(withSuccess());

        adapter.updateStock(store, cwh, pp, pv, 10);
        mockServer.verify();
    }
}
