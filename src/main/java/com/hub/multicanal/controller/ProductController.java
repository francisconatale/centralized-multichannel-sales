package com.hub.multicanal.controller;

import com.hub.multicanal.controller.dto.ProductDtos.CreateProductRequest;
import com.hub.multicanal.controller.dto.ProductDtos.ProductResponse;
import com.hub.multicanal.controller.dto.ProductDtos.PublishProductRequest;
import com.hub.multicanal.controller.dto.ProductDtos.PublishedProductResponse;
import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.Variant;
import com.hub.multicanal.repository.ProductRepository;
import com.hub.multicanal.repository.VariantRepository;
import com.hub.multicanal.service.CatalogPublishService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductRepository productRepository;
    private final VariantRepository variantRepository;
    private final CatalogPublishService catalogPublishService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(@Valid @RequestBody CreateProductRequest request) {
        Product product = productRepository.save(new Product(
                request.title(),
                request.description() != null ? request.description() : "",
                request.brand() != null ? request.brand() : "",
                request.attributes() != null ? request.attributes() : Map.of()));

        List<Variant> variants = request.variants().stream()
                .map(variantRequest -> Variant.create(product, variantRequest.sku(), variantRequest.price()))
                .toList();
        List<Variant> savedVariants = variantRepository.saveAll(variants);

        return ProductResponse.from(product, savedVariants);
    }

    @GetMapping
    public List<ProductResponse> listProducts() {
        return productRepository.findAll().stream()
                .map(product -> ProductResponse.from(product, variantRepository.findByProductId(product.getId())))
                .toList();
    }

    @PostMapping("/{productId}/publish")
    @ResponseStatus(HttpStatus.CREATED)
    public List<PublishedProductResponse> publishProduct(
            @PathVariable UUID productId,
            @Valid @RequestBody PublishProductRequest request) {
        return catalogPublishService.publishProductToStore(
                        productId,
                        request.connectedStoreId(),
                        request.categoryId() != null ? request.categoryId() : "")
                .stream()
                .map(PublishedProductResponse::from)
                .toList();
    }
}
