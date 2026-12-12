package com.hub.multicanal.service;

import com.hub.multicanal.adapter.ChannelAdapter;
import com.hub.multicanal.adapter.NoOpChannelAdapter;
import com.hub.multicanal.adapter.PublishResult;
import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.Variant;
import com.hub.multicanal.model.channels.Channel;
import com.hub.multicanal.model.channels.ConnectedStore;
import com.hub.multicanal.model.channels.PublishedProduct;
import com.hub.multicanal.repository.ConnectedStoreRepository;
import com.hub.multicanal.repository.ProductRepository;
import com.hub.multicanal.repository.PublishedProductRepository;
import com.hub.multicanal.repository.PublishedVariantRepository;
import com.hub.multicanal.repository.VariantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CatalogPublishService {

    private final ProductRepository productRepository;
    private final VariantRepository variantRepository;
    private final ConnectedStoreRepository connectedStoreRepository;
    private final PublishedProductRepository publishedProductRepository;
    private final PublishedVariantRepository publishedVariantRepository;
    private final Map<Channel, ChannelAdapter> adapters;

    public CatalogPublishService(
            ProductRepository productRepository,
            VariantRepository variantRepository,
            ConnectedStoreRepository connectedStoreRepository,
            PublishedProductRepository publishedProductRepository,
            PublishedVariantRepository publishedVariantRepository,
            List<ChannelAdapter> adapterList) {
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
        this.connectedStoreRepository = connectedStoreRepository;
        this.publishedProductRepository = publishedProductRepository;
        this.publishedVariantRepository = publishedVariantRepository;
        this.adapters = new EnumMap<>(Channel.class);
        for (ChannelAdapter adapter : adapterList) {
            if (adapter.supports() != null) {
                this.adapters.put(adapter.supports(), adapter);
            }
        }
    }

    @Transactional
    public List<PublishedProduct> publishProductToStore(UUID productId, UUID connectedStoreId, String categoryId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        ConnectedStore store = connectedStoreRepository.findById(connectedStoreId)
                .orElseThrow(() -> new IllegalArgumentException("ConnectedStore not found"));
        List<Variant> variants = variantRepository.findByProductId(productId);

        ChannelAdapter adapter = adapters.getOrDefault(store.getChannel(), NoOpChannelAdapter.INSTANCE);
        List<PublishResult> results = adapter.publishProduct(store, product, variants, categoryId);

        List<PublishedProduct> savedProducts = new java.util.ArrayList<>();
        for (PublishResult result : results) {
            PublishedProduct saved = publishedProductRepository.save(result.publishedProduct());
            publishedVariantRepository.saveAll(result.publishedVariants());
            savedProducts.add(saved);
        }
        return savedProducts;
    }

    @Transactional(readOnly = true)
    public void updateProductAcrossStores(UUID productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        List<PublishedProduct> activePublications = publishedProductRepository.findByProductId(productId);
        for (PublishedProduct publishedProduct : activePublications) {
            ConnectedStore store = publishedProduct.getConnectedStore();
            ChannelAdapter adapter = adapters.getOrDefault(store.getChannel(), NoOpChannelAdapter.INSTANCE);
            adapter.updateProduct(store, publishedProduct, product);
        }
    }
}
