package com.hub.multicanal.model.channels;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "connected_stores",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_connected_store_channel_user", columnNames = {"channel", "external_user_id"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConnectedStore {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Channel channel;

    @Column(name = "external_user_id", nullable = false)
    private String externalUserId;

    @Column(name = "access_token", nullable = false)
    private String accessToken;

    @Column(name = "refresh_token")
    private String refreshToken;

    @Column(name = "expires_at")
    private Instant expiresAt;

    public ConnectedStore(
            Channel channel,
            String externalUserId,
            String accessToken,
            String refreshToken,
            Instant expiresAt) {
        if (channel == null) {
            throw new IllegalArgumentException("Channel is required");
        }
        if (externalUserId == null || externalUserId.isBlank()) {
            throw new IllegalArgumentException("External user ID is required");
        }
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException("Access token is required");
        }
        this.channel = channel;
        this.externalUserId = externalUserId;
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresAt = expiresAt;
    }

    public static ConnectedStore tiendanube(String externalUserId, String accessToken) {
        return new ConnectedStore(Channel.TIENDANUBE, externalUserId, accessToken, null, null);
    }

    public static ConnectedStore mercadolibre(String externalUserId, String accessToken, String refreshToken, Instant expiresAt) {
        return new ConnectedStore(Channel.MERCADOLIBRE, externalUserId, accessToken, refreshToken, expiresAt);
    }

    public void updateTokens(String accessToken, String refreshToken, Instant expiresAt) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException("Access token is required");
        }
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresAt = expiresAt;
    }
}
