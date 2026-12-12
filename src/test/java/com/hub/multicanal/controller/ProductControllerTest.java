package com.hub.multicanal.controller;

import com.hub.multicanal.model.canonical.Product;
import com.hub.multicanal.model.canonical.Variant;
import com.hub.multicanal.repository.ProductRepository;
import com.hub.multicanal.repository.VariantRepository;
import com.hub.multicanal.service.CatalogPublishService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductRepository productRepository;

    @MockBean
    private VariantRepository variantRepository;

    @MockBean
    private CatalogPublishService catalogPublishService;

    @Test
    @WithMockUser
    void shouldCreateProduct_whenPayloadIsValid() throws Exception {
        Product product = Product.create("Remera Básica");
        Variant variant = Variant.create(product, "REM-01", new BigDecimal("15000"));

        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(variantRepository.saveAll(anyList())).thenReturn(List.of(variant));

        String body = """
                {
                  "title": "Remera Básica",
                  "variants": [
                    {"sku": "REM-01", "price": 15000}
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Remera Básica"))
                .andExpect(jsonPath("$.variants[0].sku").value("REM-01"));
    }

    @Test
    @WithMockUser
    void shouldReturnValidationError_whenTitleIsBlankOrVariantsEmpty() throws Exception {
        String invalidBody = """
                {
                  "title": "",
                  "variants": []
                }
                """;

        mockMvc.perform(post("/api/v1/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }
}
