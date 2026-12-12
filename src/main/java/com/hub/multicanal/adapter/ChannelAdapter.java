package com.hub.multicanal.adapter;

import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.Variant;
import com.hub.multicanal.model.channels.Channel;
import com.hub.multicanal.model.channels.ConnectedStore;
import com.hub.multicanal.model.channels.ConnectedWarehouse;
import com.hub.multicanal.model.channels.PublishedProduct;
import com.hub.multicanal.model.channels.PublishedVariant;

import java.util.List;

public interface ChannelAdapter {

    Channel supports();

    List<PublishedProduct> publishProduct(
            ConnectedStore store,
            Product product,
            List<Variant> variants,
            String categoryId);

    void updateStock(
            ConnectedStore store,
            ConnectedWarehouse warehouse,
            PublishedProduct publishedProduct,
            PublishedVariant publishedVariant,
            int quantity);
}
