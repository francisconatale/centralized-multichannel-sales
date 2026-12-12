package com.hub.multicanal.repository;

import com.hub.multicanal.model.channels.PublishedVariant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PublishedVariantRepository extends JpaRepository<PublishedVariant, UUID> {
    Optional<PublishedVariant> findByPublishedProductIdAndExternalVariantId(UUID publishedProductId, String externalVariantId);
    Optional<PublishedVariant> findByVariantIdAndPublishedProductConnectedStoreId(UUID variantId, UUID connectedStoreId);
}
