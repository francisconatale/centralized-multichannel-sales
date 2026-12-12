package com.hub.multicanal.repository;

import com.hub.multicanal.model.canonical.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WarehouseRepository extends JpaRepository<Warehouse, UUID> {
    Optional<Warehouse> findByIsDefaultTrue();
}
