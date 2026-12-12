package com.hub.multicanal.controller;

import com.hub.multicanal.controller.dto.ProductDtos.CreateProductRequest;
import com.hub.multicanal.controller.dto.ProductDtos.ProductResponse;
import com.hub.multicanal.controller.dto.ProductDtos.VariantResponse;
import com.hub.multicanal.service.CatalogPublishService;
import com.hub.multicanal.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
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
    private ProductService productService;

    @MockBean
    private CatalogPublishService catalogPublishService;

    @Test
    @WithMockUser
    void shouldCreateProduct_whenPayloadIsValid() throws Exception {
        ProductResponse response = new ProductResponse(
                UUID.randomUUID(),
                "Remera Básica",
                "",
                List.of(new VariantResponse(UUID.randomUUID(), "REM-01", new BigDecimal("15000"))));

        when(productService.createProduct(any(CreateProductRequest.class))).thenReturn(response);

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
