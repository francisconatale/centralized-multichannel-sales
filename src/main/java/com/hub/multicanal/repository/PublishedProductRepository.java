package com.hub.multicanal.repository;

import com.hub.multicanal.model.channels.PublishedProduct;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PublishedProductRepository extends JpaRepository<PublishedProduct, UUID> {
    List<PublishedProduct> findByProductIdAndConnectedStoreId(UUID productId, UUID connectedStoreId);
}
