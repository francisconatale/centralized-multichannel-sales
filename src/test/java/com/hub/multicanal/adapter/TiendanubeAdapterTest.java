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
    void shouldSendStockUpdateWithAuthAndUserAgentHeaders_whenVariantTracksStock() {
        // Arrange
        ConnectedStore store = ConnectedStore.tiendanube("12345", "tn-token");
        Warehouse warehouse = new Warehouse("Principal", true);
        ConnectedWarehouse connectedWarehouse = ConnectedWarehouse.tiendanube(store, warehouse, "loc-1");
        Product product = Product.create("Remera");
        Variant variant = Variant.create(product, "REM-1", new BigDecimal("1000"));
        PublishedProduct publishedProduct = PublishedProduct.tiendanube(store, product, "999");
        PublishedVariant publishedVariant = PublishedVariant.linked(publishedProduct, variant, "888", "REM-1");

        mockServer.expect(requestTo("https://api.tiendanube.com/2025-03/12345/products/999/variants/888"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(header("Authorization", "Bearer tn-token"))
                .andExpect(header("User-Agent", "HubMulticanal/1.0"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.stock").value(15))
                .andRespond(withSuccess());

        // Act
        adapter.updateStock(store, connectedWarehouse, publishedProduct, publishedVariant, 15);

        // Assert
        mockServer.verify();
    }

    @Test
    void shouldOmitStockField_whenVariantDoesNotTrackStock() {
        // Arrange
        ConnectedStore store = ConnectedStore.tiendanube("12345", "tn-token");
        Warehouse warehouse = new Warehouse("Principal", true);
        ConnectedWarehouse connectedWarehouse = ConnectedWarehouse.tiendanube(store, warehouse, "loc-1");
        Product product = Product.create("Curso Digital");
        Variant untrackedVariant = Variant.untracked(product, "CUR-1", new BigDecimal("5000"));
        PublishedProduct publishedProduct = PublishedProduct.tiendanube(store, product, "999");
        PublishedVariant publishedVariant = PublishedVariant.linked(publishedProduct, untrackedVariant, "888", "CUR-1");

        mockServer.expect(requestTo("https://api.tiendanube.com/2025-03/12345/products/999/variants/888"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.stock").doesNotExist())
                .andRespond(withSuccess());

        // Act
        adapter.updateStock(store, connectedWarehouse, publishedProduct, publishedVariant, 10);

        // Assert
        mockServer.verify();
    }

    @Test
    void shouldPublishSingleProduct_whenVariantsHaveDifferentPrices() {
        // Arrange
        ConnectedStore store = ConnectedStore.tiendanube("12345", "tn-token");
        Product product = Product.create("Remera");
        Variant smallVariant = Variant.create(product, "REM-S", new BigDecimal("15000"));
        Variant extraLargeVariant = Variant.create(product, "REM-XXL", new BigDecimal("18000"));

        mockServer.expect(requestTo("https://api.tiendanube.com/2025-03/12345/products"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.variants.length()").value(2))
                .andRespond(withSuccess("{\"id\": 987654, \"variants\": [{\"id\": 101, \"sku\": \"REM-S\"}, {\"id\": 102, \"sku\": \"REM-XXL\"}]}", MediaType.APPLICATION_JSON));

        // Act
        List<PublishResult> publishResults = adapter.publishProduct(
                store, product, List.of(smallVariant, extraLargeVariant), "");

        // Assert
        mockServer.verify();
        assertThat(publishResults).hasSize(1);
        assertThat(publishResults.get(0).publishedProduct().getExternalProductId()).isEqualTo("987654");
        assertThat(publishResults.get(0).publishedVariants()).extracting(PublishedVariant::getExternalVariantId)
                .containsExactly("101", "102");
    }

    @Test
    void shouldUpdateNameUnpublishAndSyncImages_whenManagingPublishedProductInTiendanube() {
        // Arrange
        ConnectedStore store = ConnectedStore.tiendanube("12345", "tn-token");
        Product product = Product.create("Remera Editada");
        PublishedProduct publishedProduct = PublishedProduct.tiendanube(store, product, "987654");
        ProductImage productImage = new ProductImage(product, null, "https://cdn.hub.com/img1.jpg", 1, "Remera");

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

        // Act
        adapter.updateProduct(store, publishedProduct, product);
        adapter.pauseProduct(store, publishedProduct);
        List<PublishedImage> syncedImages = adapter.syncImages(store, publishedProduct, List.of(productImage));

        // Assert
        mockServer.verify();
        assertThat(syncedImages).hasSize(1);
        assertThat(syncedImages.get(0).getExternalImageId()).isEqualTo("555");
    }
}
