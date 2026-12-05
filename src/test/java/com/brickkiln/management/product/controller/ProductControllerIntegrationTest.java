package com.brickkiln.management.product.controller;

import com.brickkiln.management.product.dto.UpdateProductRequest;
import com.brickkiln.management.product.entity.Product;
import com.brickkiln.management.product.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    private Product product;

    @BeforeEach
    void setUp() {
        product = Product.builder()
                .productCode("QUALITY_INT_1")
                .name("Quality 1 Bricks")
                .description("Top grade")
                .bricksPerTrolley(1500)
                .active(true)
                .build();
        product = productRepository.save(product);
    }

    @Test
    @WithMockUser(authorities = {"PRODUCT_VIEW"})
    void testGetProducts_WithEntitlement_ReturnsSuccess() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    @WithMockUser(authorities = {"CUSTOMER_VIEW"}) // Missing PRODUCT_VIEW
    void testGetProducts_WithoutEntitlement_ReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
    }

    @Test
    @WithMockUser(authorities = {"PRODUCT_VIEW"})
    void testGetProductById_ReturnsProduct() throws Exception {
        mockMvc.perform(get("/api/products/" + product.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.productCode").value("QUALITY_INT_1"))
                .andExpect(jsonPath("$.data.name").value("Quality 1 Bricks"));
    }

    @Test
    @WithMockUser(authorities = {"PRODUCT_UPDATE"})
    void testUpdateProduct_WithEntitlement_ReturnsSuccess() throws Exception {
        UpdateProductRequest request = UpdateProductRequest.builder()
                .name("Premium Quality 1 Bricks")
                .description("Highest grade kiln fired bricks")
                .bricksPerTrolley(1500)
                .build();

        mockMvc.perform(put("/api/products/" + product.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Premium Quality 1 Bricks"));
    }

    @Test
    @WithMockUser(authorities = {"PRODUCT_UPDATE"})
    void testDeactivateProduct_WithEntitlement_ReturnsSuccess() throws Exception {
        mockMvc.perform(patch("/api/products/" + product.getId() + "/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
