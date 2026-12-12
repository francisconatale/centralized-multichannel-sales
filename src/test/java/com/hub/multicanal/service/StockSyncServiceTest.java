package com.hub.multicanal.service;

import com.hub.multicanal.adapter.ChannelAdapter;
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
    void shouldAdjustStockAndSyncOnlyWritableWarehouses() {
        Product product = productRepository.save(Product.create("Remera"));
        Variant variant = variantRepository.save(Variant.create(product, "REM-1", new BigDecimal("1000")));
        Warehouse warehouse = warehouseRepository.save(new Warehouse("Principal", true));
        warehouseStockRepository.save(new WarehouseStock(variant, warehouse, 10));

        ConnectedStore tnStore = connectedStoreRepository.save(ConnectedStore.tiendanube("111", "tok"));
        ConnectedStore mlStore = connectedStoreRepository.save(ConnectedStore.mercadolibre("222", "tok", "ref", null));

        connectedWarehouseRepository.save(ConnectedWarehouse.tiendanube(tnStore, warehouse, "loc-1"));
        connectedWarehouseRepository.save(ConnectedWarehouse.mercadolibre(mlStore, warehouse, "full-1", WarehouseType.MELI_FACILITY, true, 0L));

        PublishedProduct ppTn = PublishedProduct.tiendanube(tnStore, product, "999");
        PublishedProduct ppMl = PublishedProduct.mercadolibre(mlStore, product, "MLA1", "MLA1", "UP1");
        entityManager.persist(ppTn);
        entityManager.persist(ppMl);

        publishedVariantRepository.save(PublishedVariant.linked(ppTn, variant, "888", "REM-1"));
        publishedVariantRepository.save(PublishedVariant.linked(ppMl, variant, "777", "REM-1"));
        entityManager.flush();

        List<Channel> syncedChannels = new ArrayList<>();
        ChannelAdapter tnSpy = new ChannelAdapter() {
            @Override
            public Channel supports() { return Channel.TIENDANUBE; }
            @Override
            public List<PublishedProduct> publishProduct(ConnectedStore s, Product p, List<Variant> v, String cat) {
                return List.of();
            }
            @Override
            public void updateProduct(ConnectedStore s, PublishedProduct pp, Product p) {}
            @Override
            public void pauseProduct(ConnectedStore s, PublishedProduct pp) {}
            @Override
            public List<PublishedImage> syncImages(ConnectedStore s, PublishedProduct pp, List<ProductImage> imgs) {
                return List.of();
            }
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
