package com.hub.multicanal.repository;

import com.hub.multicanal.model.channels.ConnectedWarehouse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConnectedWarehouseRepository extends JpaRepository<ConnectedWarehouse, UUID> {
    List<ConnectedWarehouse> findByWarehouseIdAndIsReadOnlyFalse(UUID warehouseId);
}
