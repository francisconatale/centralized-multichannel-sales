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
    void shouldSendDistributedStockWithXVersionHeader_whenUpdatingWritableWarehouse() {
        // Arrange
        ConnectedStore store = ConnectedStore.mercadolibre("468424", "ml-token", "ml-refresh", Instant.now().plusSeconds(3600));
        Warehouse warehouse = new Warehouse("Principal", true);
        ConnectedWarehouse connectedWarehouse = ConnectedWarehouse.mercadolibre(store, warehouse, "node-1", WarehouseType.SELLING_ADDRESS, false, 42L);
        Product product = Product.create("Remera");
        Variant variant = Variant.create(product, "REM-1", new BigDecimal("1000"));
        PublishedProduct publishedProduct = PublishedProduct.mercadolibre(store, product, "MLA123", "MLA31447", "UP-999");
        PublishedVariant publishedVariant = PublishedVariant.linked(publishedProduct, variant, "VAR-1", "REM-1");

        mockServer.expect(requestTo("https://api.mercadolibre.com/user-products/UP-999/stock/type/selling_address"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(header("Authorization", "Bearer ml-token"))
                .andExpect(header("x-version", "42"))
                .andExpect(jsonPath("$.quantity").value(12))
                .andRespond(withSuccess());

        // Act
        adapter.updateStock(store, connectedWarehouse, publishedProduct, publishedVariant, 12);

        // Assert
        mockServer.verify();
    }

    @Test
    void shouldSend999Quantity_whenVariantDoesNotTrackStock() {
        // Arrange
        ConnectedStore store = ConnectedStore.mercadolibre("468424", "ml-token", "ml-refresh", Instant.now().plusSeconds(3600));
        Warehouse warehouse = new Warehouse("Principal", true);
        ConnectedWarehouse connectedWarehouse = ConnectedWarehouse.mercadolibre(store, warehouse, "node-1", WarehouseType.SELLING_ADDRESS, false, 7L);
        Product product = Product.create("Curso");
        Variant untrackedVariant = Variant.untracked(product, "CUR-1", new BigDecimal("5000"));
        PublishedProduct publishedProduct = PublishedProduct.mercadolibre(store, product, "MLA123", "MLA31447", "UP-999");
        PublishedVariant publishedVariant = PublishedVariant.linked(publishedProduct, untrackedVariant, "", "CUR-1");

        mockServer.expect(requestTo("https://api.mercadolibre.com/user-products/UP-999/stock/type/selling_address"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.quantity").value(999))
                .andRespond(withSuccess());

        // Act
        adapter.updateStock(store, connectedWarehouse, publishedProduct, publishedVariant, 5);

        // Assert
        mockServer.verify();
    }

    @Test
    void shouldThrowIllegalStateException_whenUpdatingStockOnReadOnlyFullWarehouse() {
        // Arrange
        ConnectedStore store = ConnectedStore.mercadolibre("468424", "ml-token", "ml-refresh", Instant.now().plusSeconds(3600));
        Warehouse fullWarehouse = new Warehouse("Full ML", false);
        ConnectedWarehouse readOnlyConnectedWarehouse = ConnectedWarehouse.mercadolibre(store, fullWarehouse, "full-1", WarehouseType.MELI_FACILITY, true, 1L);
        Product product = Product.create("Remera");
        Variant variant = Variant.create(product, "REM-1", new BigDecimal("1000"));
        PublishedProduct publishedProduct = PublishedProduct.mercadolibre(store, product, "MLA123", "MLA31447", "UP-999");
        PublishedVariant publishedVariant = PublishedVariant.linked(publishedProduct, variant, "VAR-1", "REM-1");

        // Act & Assert
        assertThatThrownBy(() -> adapter.updateStock(store, readOnlyConnectedWarehouse, publishedProduct, publishedVariant, 5))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldSplitIntoMultiplePublishedProducts_whenVariantsHaveDifferentPrices() {
        // Arrange
        ConnectedStore store = ConnectedStore.mercadolibre("468424", "ml-token", "ml-refresh", Instant.now().plusSeconds(3600));
        Product product = Product.create("Remera");
        Variant smallVariant = Variant.create(product, "REM-S", new BigDecimal("15000"));
        Variant mediumVariant = Variant.create(product, "REM-M", new BigDecimal("15000"));
        Variant extraLargeVariant = Variant.create(product, "REM-XXL", new BigDecimal("18000"));

        String itemResponseOne = """
                {
                  "id": "MLA111",
                  "site_id": "MLA",
                  "title": "Remera",
                  "seller_id": 468424,
                  "category_id": "MLA31447",
                  "user_product_id": "UP111",
                  "price": 15000,
                  "currency_id": "ARS",
                  "available_quantity": 10,
                  "buying_mode": "buy_it_now",
                  "listing_type_id": "gold_special",
                  "permalink": "https://articulo.mercadolibre.com.ar/MLA-111-remera-_JM",
                  "status": "active",
                  "variations": [
                    {"id": 1001, "price": 15000, "available_quantity": 5},
                    {"id": 1002, "price": 15000, "available_quantity": 5}
                  ]
                }
                """;

        String itemResponseTwo = """
                {
                  "id": "MLA222",
                  "site_id": "MLA",
                  "title": "Remera",
                  "seller_id": 468424,
                  "category_id": "MLA31447",
                  "user_product_id": "UP222",
                  "price": 18000,
                  "currency_id": "ARS",
                  "available_quantity": 3,
                  "buying_mode": "buy_it_now",
                  "listing_type_id": "gold_special",
                  "permalink": "https://articulo.mercadolibre.com.ar/MLA-222-remera-_JM",
                  "status": "active",
                  "variations": [
                    {"id": 2001, "price": 18000, "available_quantity": 3}
                  ]
                }
                """;

        mockServer.expect(requestTo("https://api.mercadolibre.com/items"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.price").value(15000))
                .andExpect(jsonPath("$.variations.length()").value(2))
                .andRespond(withSuccess(itemResponseOne, MediaType.APPLICATION_JSON));

        mockServer.expect(requestTo("https://api.mercadolibre.com/items"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.price").value(18000))
                .andExpect(jsonPath("$.variations.length()").value(1))
                .andRespond(withSuccess(itemResponseTwo, MediaType.APPLICATION_JSON));

        // Act
        List<PublishResult> publishResults = adapter.publishProduct(
                store, product, List.of(smallVariant, mediumVariant, extraLargeVariant), "MLA31447");

        // Assert
        mockServer.verify();
        assertThat(publishResults).hasSize(2);
        assertThat(publishResults).extracting(publishResult -> publishResult.publishedProduct().getExternalProductId())
                .containsExactly("MLA111", "MLA222");
        assertThat(publishResults.get(0).publishedVariants()).extracting(PublishedVariant::getExternalVariantId)
                .containsExactly("1001", "1002");
        assertThat(publishResults.get(1).publishedVariants()).extracting(PublishedVariant::getExternalVariantId)
                .containsExactly("2001");
    }

    @Test
    void shouldUpdateTitlePauseListingAndSyncImages_whenManagingPublishedProductInMercadoLibre() {
        // Arrange
        ConnectedStore store = ConnectedStore.mercadolibre("468424", "ml-token", "ml-refresh", Instant.now().plusSeconds(3600));
        Product product = Product.create("Remera Editada");
        PublishedProduct publishedProduct = PublishedProduct.mercadolibre(store, product, "MLA111", "MLA31447", "UP111");
        ProductImage productImage = new ProductImage(product, null, "https://cdn.hub.com/img1.jpg", 1, "Remera");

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

        // Act
        adapter.updateProduct(store, publishedProduct, product);
        adapter.pauseProduct(store, publishedProduct);
        List<PublishedImage> syncedImages = adapter.syncImages(store, publishedProduct, List.of(productImage));

        // Assert
        mockServer.verify();
        assertThat(syncedImages).hasSize(1);
    }
}
