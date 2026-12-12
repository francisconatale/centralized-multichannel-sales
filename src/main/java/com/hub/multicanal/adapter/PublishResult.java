package com.hub.multicanal.adapter;

import com.hub.multicanal.model.channels.PublishedProduct;
import com.hub.multicanal.model.channels.PublishedVariant;

import java.util.List;

public record PublishResult(
        PublishedProduct publishedProduct,
        List<PublishedVariant> publishedVariants) {
}
