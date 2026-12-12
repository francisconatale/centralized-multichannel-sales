package com.hub.multicanal.model.channels;

import com.hub.multicanal.model.canonical.Warehouse;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(
    name = "connected_warehouses",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_connected_warehouse_store_wh", columnNames = {"connected_store_id", "warehouse_id"}),
        @UniqueConstraint(name = "uk_connected_warehouse_store_ext", columnNames = {"connected_store_id", "external_warehouse_id"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConnectedWarehouse {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "connected_store_id", nullable = false)
    private ConnectedStore connectedStore;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @Column(name = "external_warehouse_id", nullable = false)
    private String externalWarehouseId;

    @Enumerated(EnumType.STRING)
    @Column(name = "warehouse_type")
    private WarehouseType warehouseType;

    @Column(name = "is_read_only", nullable = false)
    private boolean isReadOnly = false;

    @Column(name = "last_x_version")
    private Long lastXVersion;

    public ConnectedWarehouse(
            ConnectedStore connectedStore,
            Warehouse warehouse,
            String externalWarehouseId,
            WarehouseType warehouseType,
            boolean isReadOnly,
            Long lastXVersion) {
        if (connectedStore == null || warehouse == null) {
            throw new IllegalArgumentException("ConnectedStore and Warehouse are required");
        }
        if (externalWarehouseId == null || externalWarehouseId.isBlank()) {
            throw new IllegalArgumentException("External warehouse ID is required");
        }
        this.connectedStore = connectedStore;
        this.warehouse = warehouse;
        this.externalWarehouseId = externalWarehouseId;
        this.warehouseType = warehouseType;
        this.isReadOnly = isReadOnly;
        this.lastXVersion = lastXVersion;
    }

    public static ConnectedWarehouse tiendanube(ConnectedStore store, Warehouse warehouse, String externalWarehouseId) {
        return new ConnectedWarehouse(store, warehouse, externalWarehouseId, null, false, null);
    }

    public static ConnectedWarehouse mercadolibre(
            ConnectedStore store,
            Warehouse warehouse,
            String externalWarehouseId,
            WarehouseType type,
            boolean isReadOnly,
            Long lastXVersion) {
        return new ConnectedWarehouse(store, warehouse, externalWarehouseId, type, isReadOnly, lastXVersion);
    }

    public void updateLastXVersion(Long lastXVersion) {
        this.lastXVersion = lastXVersion;
    }
}
