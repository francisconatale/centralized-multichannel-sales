package com.hub.multicanal.repository;

import com.hub.multicanal.model.canonical.WarehouseStock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WarehouseStockRepository extends JpaRepository<WarehouseStock, UUID> {
    Optional<WarehouseStock> findByVariantIdAndWarehouseId(UUID variantId, UUID warehouseId);
}
