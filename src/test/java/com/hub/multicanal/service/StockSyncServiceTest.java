package com.hub.multicanal.service;

import com.hub.multicanal.adapter.ChannelAdapter;
import com.hub.multicanal.model.canonical.Product;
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
    void shouldAdjustStockAndSyncOnlyWritableWarehouses() {
        Product product = productRepository.save(new Product("Remera", null, null, null));
        Variant variant = variantRepository.save(new Variant(product, "REM-1", null, new BigDecimal("1000"), null, true, null, null));
        Warehouse warehouse = warehouseRepository.save(new Warehouse("Principal", true));
        warehouseStockRepository.save(new WarehouseStock(variant, warehouse, 10));

        ConnectedStore tnStore = connectedStoreRepository.save(new ConnectedStore(Channel.TIENDANUBE, "111", "tok", null, null));
        ConnectedStore mlStore = connectedStoreRepository.save(new ConnectedStore(Channel.MERCADOLIBRE, "222", "tok", "ref", null));

        connectedWarehouseRepository.save(new ConnectedWarehouse(tnStore, warehouse, "loc-1", null, false, null));
        connectedWarehouseRepository.save(new ConnectedWarehouse(mlStore, warehouse, "full-1", WarehouseType.MELI_FACILITY, true, null));

        PublishedProduct ppTn = new PublishedProduct(tnStore, product, "999", null, null, null, null);
        PublishedProduct ppMl = new PublishedProduct(mlStore, product, "MLA1", "MLA1", null, null, "UP1");
        entityManager.persist(ppTn);
        entityManager.persist(ppMl);

        publishedVariantRepository.save(new PublishedVariant(ppTn, variant, "888", "REM-1", null, null, SyncStatus.LINKED));
        publishedVariantRepository.save(new PublishedVariant(ppMl, variant, "777", "REM-1", null, null, SyncStatus.LINKED));
        entityManager.flush();

        List<Channel> syncedChannels = new ArrayList<>();
        ChannelAdapter tnSpy = new ChannelAdapter() {
            @Override
            public Channel supports() { return Channel.TIENDANUBE; }
            @Override
            public void updateStock(ConnectedStore s, ConnectedWarehouse w, PublishedProduct pp, PublishedVariant pv, int qty) {
                syncedChannels.add(s.getChannel());
                assertThat(qty).isEqualTo(7);
            }
        };

        StockSyncService service = new StockSyncService(
                warehouseStockRepository,
                connectedWarehouseRepository,
                publishedVariantRepository,
                List.of(tnSpy));

        service.adjustAndSyncStock(variant.getId(), warehouse.getId(), -3);

        assertThat(syncedChannels).containsExactly(Channel.TIENDANUBE);
        assertThat(warehouseStockRepository.findByVariantIdAndWarehouseId(variant.getId(), warehouse.getId()))
                .get()
                .extracting(WarehouseStock::getQuantity)
                .isEqualTo(7);
    }
}
