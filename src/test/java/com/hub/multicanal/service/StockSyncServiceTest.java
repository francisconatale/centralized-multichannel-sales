package com.hub.multicanal.service;

import com.hub.multicanal.adapter.ChannelAdapter;
import com.hub.multicanal.adapter.PublishResult;
import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.ProductImage;
import com.hub.multicanal.model.canonical.Variant;
import com.hub.multicanal.model.canonical.Warehouse;
import com.hub.multicanal.model.canonical.WarehouseStock;
import com.hub.multicanal.model.channels.*;
import com.hub.multicanal.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class StockSyncServiceTest {

    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private VariantRepository variantRepository;
    @Autowired
    private WarehouseRepository warehouseRepository;
    @Autowired
    private WarehouseStockRepository warehouseStockRepository;
    @Autowired
    private ConnectedStoreRepository connectedStoreRepository;
    @Autowired
    private ConnectedWarehouseRepository connectedWarehouseRepository;
    @Autowired
    private PublishedVariantRepository publishedVariantRepository;
    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    @Test
    void shouldAdjustStockAndSyncOnlyWritableWarehouses_whenBothWritableAndReadOnlyWarehousesExist() {
        // Arrange
        Product product = productRepository.save(Product.create("Remera"));
        Variant variant = variantRepository.save(Variant.create(product, "REM-1", new BigDecimal("1000")));
        Warehouse warehouse = warehouseRepository.save(new Warehouse("Principal", true));
        warehouseStockRepository.save(new WarehouseStock(variant, warehouse, 10));

        ConnectedStore tiendanubeStore = connectedStoreRepository.save(ConnectedStore.tiendanube("111", "tok"));
        ConnectedStore mercadoLibreStore = connectedStoreRepository.save(ConnectedStore.mercadolibre("222", "tok", "ref", null));

        connectedWarehouseRepository.save(ConnectedWarehouse.tiendanube(tiendanubeStore, warehouse, "loc-1"));
        connectedWarehouseRepository.save(ConnectedWarehouse.mercadolibre(mercadoLibreStore, warehouse, "full-1", WarehouseType.MELI_FACILITY, true, 0L));

        PublishedProduct tiendanubeProduct = PublishedProduct.tiendanube(tiendanubeStore, product, "999");
        PublishedProduct mercadoLibreProduct = PublishedProduct.mercadolibre(mercadoLibreStore, product, "MLA1", "MLA1", "UP1");
        entityManager.persist(tiendanubeProduct);
        entityManager.persist(mercadoLibreProduct);

        publishedVariantRepository.save(PublishedVariant.linked(tiendanubeProduct, variant, "888", "REM-1"));
        publishedVariantRepository.save(PublishedVariant.linked(mercadoLibreProduct, variant, "777", "REM-1"));
        entityManager.flush();

        List<Channel> syncedChannels = new ArrayList<>();
        ChannelAdapter tiendanubeSpy = new ChannelAdapter() {
            @Override
            public Channel supports() { return Channel.TIENDANUBE; }
            @Override
            public List<PublishResult> publishProduct(ConnectedStore store, Product prod, List<Variant> variants, String categoryId) {
                return List.of();
            }
            @Override
            public void updateProduct(ConnectedStore store, PublishedProduct publishedProduct, Product prod) {}
            @Override
            public void pauseProduct(ConnectedStore store, PublishedProduct publishedProduct) {}
            @Override
            public List<PublishedImage> syncImages(ConnectedStore store, PublishedProduct publishedProduct, List<ProductImage> images) {
                return List.of();
            }
            @Override
            public void updateStock(ConnectedStore store, ConnectedWarehouse connectedWarehouse, PublishedProduct publishedProduct, PublishedVariant publishedVariant, int quantity) {
                syncedChannels.add(store.getChannel());
                assertThat(quantity).isEqualTo(7);
            }
        };

        StockSyncService service = new StockSyncService(
                warehouseStockRepository,
                connectedWarehouseRepository,
                publishedVariantRepository,
                List.of(tiendanubeSpy));

        // Act
        service.adjustAndSyncStock(variant.getId(), warehouse.getId(), -3);

        // Assert
        assertThat(syncedChannels).containsExactly(Channel.TIENDANUBE);
        assertThat(warehouseStockRepository.findByVariantIdAndWarehouseId(variant.getId(), warehouse.getId()))
                .get()
                .extracting(WarehouseStock::getQuantity)
                .isEqualTo(7);
    }
}
