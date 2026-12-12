package com.hub.multicanal.model.canonical;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(
    name = "warehouse_stocks",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_warehouse_stock_variant_warehouse", columnNames = {"variant_id", "warehouse_id"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WarehouseStock {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private Variant variant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @Column(nullable = false)
    private Integer quantity = 0;

    public WarehouseStock(Variant variant, Warehouse warehouse, Integer quantity) {
        if (variant == null || warehouse == null) {
            throw new IllegalArgumentException("Variant and Warehouse are required");
        }
        if (quantity == null || quantity < 0) {
            throw new IllegalArgumentException("Quantity must be non-negative");
        }
        this.variant = variant;
        this.warehouse = warehouse;
        this.quantity = quantity;
    }

    public void adjustQuantity(int delta) {
        int next = this.quantity + delta;
        if (next < 0) {
            throw new IllegalStateException("Insufficient stock in warehouse");
        }
        this.quantity = next;
    }
}
