package com.hub.multicanal.repository;

import com.hub.multicanal.model.channels.Channel;
import com.hub.multicanal.model.channels.ConnectedStore;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ConnectedStoreRepository extends JpaRepository<ConnectedStore, UUID> {
    Optional<ConnectedStore> findByChannelAndExternalUserId(Channel channel, String externalUserId);
}
