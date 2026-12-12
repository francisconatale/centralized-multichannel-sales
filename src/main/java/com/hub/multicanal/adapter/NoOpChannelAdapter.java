package com.hub.multicanal.adapter;

import com.hub.multicanal.model.channels.Channel;
import com.hub.multicanal.model.channels.ConnectedStore;
import com.hub.multicanal.model.channels.ConnectedWarehouse;
import com.hub.multicanal.model.channels.PublishedProduct;
import com.hub.multicanal.model.channels.PublishedVariant;

public final class NoOpChannelAdapter implements ChannelAdapter {

    public static final NoOpChannelAdapter INSTANCE = new NoOpChannelAdapter();

    private NoOpChannelAdapter() {
    }

    @Override
    public Channel supports() {
        return null;
    }

    @Override
    public void updateStock(
            ConnectedStore store,
            ConnectedWarehouse warehouse,
            PublishedProduct publishedProduct,
            PublishedVariant publishedVariant,
            int quantity) {
        // Null Object: intentionally does nothing when no adapter is registered for a channel
    }
}
