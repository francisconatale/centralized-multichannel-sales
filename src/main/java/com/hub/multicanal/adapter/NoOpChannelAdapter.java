package com.hub.multicanal.adapter;

import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.ProductImage;
import com.hub.multicanal.model.canonical.Variant;
import com.hub.multicanal.model.channels.Channel;
import com.hub.multicanal.model.channels.ConnectedStore;
import com.hub.multicanal.model.channels.ConnectedWarehouse;
import com.hub.multicanal.model.channels.PublishedImage;
import com.hub.multicanal.model.channels.PublishedProduct;
import com.hub.multicanal.model.channels.PublishedVariant;

import java.util.List;

public final class NoOpChannelAdapter implements ChannelAdapter {

    public static final NoOpChannelAdapter INSTANCE = new NoOpChannelAdapter();

    private NoOpChannelAdapter() {
    }

    @Override
    public Channel supports() {
        return null;
    }

    @Override
    public List<PublishedProduct> publishProduct(
            ConnectedStore store,
            Product product,
            List<Variant> variants,
            String categoryId) {
        return List.of();
    }

    @Override
    public void updateProduct(ConnectedStore store, PublishedProduct publishedProduct, Product product) {
    }

    @Override
    public void pauseProduct(ConnectedStore store, PublishedProduct publishedProduct) {
    }

    @Override
    public List<PublishedImage> syncImages(
            ConnectedStore store,
            PublishedProduct publishedProduct,
            List<ProductImage> images) {
        return List.of();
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
