package com.hub.multicanal.service;

import com.hub.multicanal.controller.dto.ProductDtos.CreateProductRequest;
import com.hub.multicanal.controller.dto.ProductDtos.ProductResponse;
import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.Variant;
import com.hub.multicanal.repository.ProductRepository;
import com.hub.multicanal.repository.VariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final VariantRepository variantRepository;

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        Product product = productRepository.save(new Product(
                request.title(),
                request.description(),
                request.brand(),
                request.attributes()));

        List<Variant> variants = request.variants().stream()
                .map(variantRequest -> Variant.create(product, variantRequest.sku(), variantRequest.price()))
                .toList();
        List<Variant> savedVariants = variantRepository.saveAll(variants);

        return ProductResponse.from(product, savedVariants);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> listProducts() {
        return productRepository.findAll().stream()
                .map(product -> ProductResponse.from(product, variantRepository.findByProductId(product.getId())))
                .toList();
    }
}
