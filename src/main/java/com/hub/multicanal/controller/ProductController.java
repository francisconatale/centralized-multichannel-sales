package com.hub.multicanal.controller;

import com.hub.multicanal.controller.dto.ProductDtos.CreateProductRequest;
import com.hub.multicanal.controller.dto.ProductDtos.ProductResponse;
import com.hub.multicanal.controller.dto.ProductDtos.PublishProductsRequest;
import com.hub.multicanal.controller.dto.ProductDtos.PublishedProductResponse;
import com.hub.multicanal.service.CatalogPublishService;
import com.hub.multicanal.service.CatalogPublishService.PublishTarget;
import com.hub.multicanal.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final CatalogPublishService catalogPublishService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(@Valid @RequestBody CreateProductRequest request) {
        return productService.createProduct(request);
    }

    @GetMapping
    public List<ProductResponse> listProducts() {
        return productService.listProducts();
    }

    @PostMapping("/{productId}/publish")
    @ResponseStatus(HttpStatus.CREATED)
    public List<PublishedProductResponse> publishProduct(
            @PathVariable UUID productId,
            @Valid @RequestBody PublishProductsRequest request) {
        List<PublishTarget> targets = request.targets().stream()
                .map(target -> new PublishTarget(target.connectedStoreId(), target.categoryId()))
                .toList();

        return catalogPublishService.publishProductToStores(productId, targets)
                .stream()
                .map(PublishedProductResponse::from)
                .toList();
    }
}
