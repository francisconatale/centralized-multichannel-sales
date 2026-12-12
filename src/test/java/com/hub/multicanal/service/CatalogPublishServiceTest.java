package com.hub.multicanal.service;

import com.hub.multicanal.adapter.MercadoLibreAdapter;
import com.hub.multicanal.adapter.TiendanubeAdapter;
import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.Variant;
import com.hub.multicanal.model.channels.ConnectedStore;
import com.hub.multicanal.model.channels.PublishedProduct;
import com.hub.multicanal.repository.ConnectedStoreRepository;
import com.hub.multicanal.repository.ProductRepository;
import com.hub.multicanal.repository.PublishedProductRepository;
import com.hub.multicanal.repository.PublishedVariantRepository;
import com.hub.multicanal.repository.VariantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CatalogPublishServiceTest {

    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private VariantRepository variantRepository;
    @Autowired
    private ConnectedStoreRepository connectedStoreRepository;
    @Autowired
    private PublishedProductRepository publishedProductRepository;
    @Autowired
    private PublishedVariantRepository publishedVariantRepository;

    @Test
    void shouldPersistCreatedPublishedProducts_whenPublishingToMercadoLibreAndTiendanube() {
        // Arrange
        Product product = productRepository.save(Product.create("Remera Básica"));
        variantRepository.save(Variant.create(product, "REM-S", new BigDecimal("15000")));
        variantRepository.save(Variant.create(product, "REM-XXL", new BigDecimal("18000")));

        ConnectedStore tiendanubeStore = connectedStoreRepository.save(ConnectedStore.tiendanube("12345", "tn-tok"));
        ConnectedStore mercadoLibreStore = connectedStoreRepository.save(
                ConnectedStore.mercadolibre("468424", "ml-tok", "ml-ref", Instant.now().plusSeconds(3600)));

        RestClient.Builder tiendanubeBuilder = RestClient.builder();
        MockRestServiceServer tiendanubeServer = MockRestServiceServer.bindTo(tiendanubeBuilder).build();
        tiendanubeServer.expect(requestTo("https://api.tiendanube.com/2025-03/12345/products"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"id\": 987654}", MediaType.APPLICATION_JSON));

        RestClient.Builder mercadoLibreBuilder = RestClient.builder();
        MockRestServiceServer mercadoLibreServer = MockRestServiceServer.bindTo(mercadoLibreBuilder).build();
        mercadoLibreServer.expect(requestTo("https://api.mercadolibre.com/items"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"id\": \"MLA111\", \"user_product_id\": \"UP111\"}", MediaType.APPLICATION_JSON));
        mercadoLibreServer.expect(requestTo("https://api.mercadolibre.com/items"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"id\": \"MLA222\", \"user_product_id\": \"UP222\"}", MediaType.APPLICATION_JSON));

        CatalogPublishService service = new CatalogPublishService(
                productRepository,
                variantRepository,
                connectedStoreRepository,
                publishedProductRepository,
                publishedVariantRepository,
                List.of(new TiendanubeAdapter(tiendanubeBuilder), new MercadoLibreAdapter(mercadoLibreBuilder)));

        // Act
        List<PublishedProduct> tiendanubePublished = service.publishProductToStore(product.getId(), tiendanubeStore.getId(), "");
        List<PublishedProduct> mercadoLibrePublished = service.publishProductToStore(product.getId(), mercadoLibreStore.getId(), "MLA31447");

        // Assert
        tiendanubeServer.verify();
        mercadoLibreServer.verify();

        assertThat(tiendanubePublished).hasSize(1);
        assertThat(publishedProductRepository.findByProductIdAndConnectedStoreId(product.getId(), tiendanubeStore.getId()))
                .hasSize(1);

        assertThat(mercadoLibrePublished).hasSize(2);
        assertThat(publishedProductRepository.findByProductIdAndConnectedStoreId(product.getId(), mercadoLibreStore.getId()))
                .extracting(PublishedProduct::getExternalProductId)
                .containsExactlyInAnyOrder("MLA111", "MLA222");
    }

    @Test
    void shouldUpdateProductAcrossAllActivePublishedStores() {
        Product product = productRepository.save(Product.create("Remera Editada"));
        ConnectedStore tiendanubeStore = connectedStoreRepository.save(ConnectedStore.tiendanube("12345", "tn-tok"));
        ConnectedStore mercadoLibreStore = connectedStoreRepository.save(
                ConnectedStore.mercadolibre("468424", "ml-tok", "ml-ref", Instant.now().plusSeconds(3600)));

        publishedProductRepository.save(PublishedProduct.tiendanube(tiendanubeStore, product, "987654"));
        publishedProductRepository.save(PublishedProduct.mercadolibre(mercadoLibreStore, product, "MLA111", "MLA31447", "UP111"));

        RestClient.Builder tiendanubeBuilder = RestClient.builder();
        MockRestServiceServer tiendanubeServer = MockRestServiceServer.bindTo(tiendanubeBuilder).build();
        tiendanubeServer.expect(requestTo("https://api.tiendanube.com/2025-03/12345/products/987654"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess());

        RestClient.Builder mercadoLibreBuilder = RestClient.builder();
        MockRestServiceServer mercadoLibreServer = MockRestServiceServer.bindTo(mercadoLibreBuilder).build();
        mercadoLibreServer.expect(requestTo("https://api.mercadolibre.com/items/MLA111"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess());

        CatalogPublishService service = new CatalogPublishService(
                productRepository,
                variantRepository,
                connectedStoreRepository,
                publishedProductRepository,
                publishedVariantRepository,
                List.of(new TiendanubeAdapter(tiendanubeBuilder), new MercadoLibreAdapter(mercadoLibreBuilder)));

        service.updateProductAcrossStores(product.getId());

        tiendanubeServer.verify();
        mercadoLibreServer.verify();
    }
}
