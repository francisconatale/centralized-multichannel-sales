package com.hub.multicanal.repository;

import com.hub.multicanal.model.canonical.Variant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VariantRepository extends JpaRepository<Variant, UUID> {
    Optional<Variant> findBySku(String sku);
    List<Variant> findByProductId(UUID productId);
}
