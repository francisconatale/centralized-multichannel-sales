package com.hub.multicanal.service;

import com.hub.multicanal.adapter.ChannelAdapter;
import com.hub.multicanal.adapter.NoOpChannelAdapter;
import com.hub.multicanal.model.canonical.WarehouseStock;
import com.hub.multicanal.model.channels.Channel;
import com.hub.multicanal.model.channels.ConnectedWarehouse;
import com.hub.multicanal.model.channels.PublishedVariant;
import com.hub.multicanal.repository.ConnectedWarehouseRepository;
import com.hub.multicanal.repository.PublishedVariantRepository;
import com.hub.multicanal.repository.WarehouseStockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class StockSyncService {

    private final WarehouseStockRepository warehouseStockRepository;
    private final ConnectedWarehouseRepository connectedWarehouseRepository;
    private final PublishedVariantRepository publishedVariantRepository;
    private final Map<Channel, ChannelAdapter> adapters;

    public StockSyncService(
            WarehouseStockRepository warehouseStockRepository,
            ConnectedWarehouseRepository connectedWarehouseRepository,
            PublishedVariantRepository publishedVariantRepository,
            List<ChannelAdapter> adapterList) {
        this.warehouseStockRepository = warehouseStockRepository;
        this.connectedWarehouseRepository = connectedWarehouseRepository;
        this.publishedVariantRepository = publishedVariantRepository;
        this.adapters = new EnumMap<>(Channel.class);
        for (ChannelAdapter adapter : adapterList) {
            if (adapter.supports() != null) {
                this.adapters.put(adapter.supports(), adapter);
            }
        }
    }

    @Transactional
    public void adjustAndSyncStock(UUID variantId, UUID warehouseId, int delta) {
        WarehouseStock stock = warehouseStockRepository.findByVariantIdAndWarehouseId(variantId, warehouseId)
                .orElseThrow(() -> new IllegalArgumentException("WarehouseStock not found"));

        stock.adjustQuantity(delta);
        warehouseStockRepository.save(stock);

        List<ConnectedWarehouse> writableWarehouses =
                connectedWarehouseRepository.findByWarehouseIdAndIsReadOnlyFalse(warehouseId);

        for (ConnectedWarehouse connectedWarehouse : writableWarehouses) {
            publishedVariantRepository.findByVariantIdAndPublishedProductConnectedStoreId(
                    variantId, connectedWarehouse.getConnectedStore().getId())
                    .ifPresent(publishedVariant -> syncToChannel(connectedWarehouse, publishedVariant, stock.getQuantity()));
        }
    }

    private void syncToChannel(
            ConnectedWarehouse connectedWarehouse,
            PublishedVariant publishedVariant,
            int quantity) {
        ChannelAdapter adapter = adapters.getOrDefault(
                connectedWarehouse.getConnectedStore().getChannel(),
                NoOpChannelAdapter.INSTANCE);
        adapter.updateStock(
                connectedWarehouse.getConnectedStore(),
                connectedWarehouse,
                publishedVariant.getPublishedProduct(),
                publishedVariant,
                quantity);
    }
}
