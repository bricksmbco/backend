package com.brickkiln.management.product.controller;

import com.brickkiln.management.product.dto.CreateProductPriceRequest;
import com.brickkiln.management.product.dto.UpdateProductPriceRequest;
import com.brickkiln.management.product.entity.Product;
import com.brickkiln.management.product.entity.ProductPrice;
import com.brickkiln.management.product.repository.ProductPriceRepository;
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

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProductPriceControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductPriceRepository productPriceRepository;

    private Product product;
    private ProductPrice activePrice;

    @BeforeEach
    void setUp() {
        product = Product.builder()
                .productCode("QUALITY_INT_PRICE")
                .name("Quality 1 Bricks")
                .bricksPerTrolley(1500)
                .active(true)
                .build();
        product = productRepository.save(product);

        activePrice = ProductPrice.builder()
                .product(product)
                .pricePerTrolley(BigDecimal.valueOf(13500.00))
                .effectiveFrom(LocalDate.now().minusMonths(1))
                .effectiveTo(null)
                .build();
        activePrice = productPriceRepository.save(activePrice);
    }

    @Test
    @WithMockUser(authorities = {"PRODUCT_VIEW"})
    void testGetPriceHistory_ReturnsHistory() throws Exception {
        mockMvc.perform(get("/api/products/" + product.getId() + "/prices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].pricePerTrolley").value(13500.0));
    }

    @Test
    @WithMockUser(authorities = {"PRODUCT_VIEW"})
    void testGetCurrentPrice_ReturnsCurrentActivePrice() throws Exception {
        mockMvc.perform(get("/api/products/" + product.getId() + "/prices/current"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.pricePerTrolley").value(13500.0))
                .andExpect(jsonPath("$.data.pricePerBrick").value(9.0)); // 13500 / 1500 = 9.0000
    }

    @Test
    @WithMockUser(authorities = {"PRODUCT_PRICE_CREATE", "PRODUCT_PRICE_UPDATE"})
    void testAddPrice_WithEntitlement_ReturnsCreated() throws Exception {
        // Create another product without price
        Product newProd = Product.builder()
                .productCode("QUALITY_NEW")
                .name("Quality New")
                .bricksPerTrolley(1500)
                .active(true)
                .build();
        newProd = productRepository.save(newProd);

        CreateProductPriceRequest request = CreateProductPriceRequest.builder()
                .pricePerTrolley(BigDecimal.valueOf(14000.00))
                .effectiveFrom(LocalDate.now())
                .effectiveTo(null)
                .build();

        mockMvc.perform(post("/api/products/" + newProd.getId() + "/prices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.pricePerTrolley").value(14000.0));
    }

    @Test
    @WithMockUser(authorities = {"PRODUCT_PRICE_CREATE", "PRODUCT_PRICE_UPDATE"})
    void testUpdatePrice_WithEntitlement_ReturnsSuccess() throws Exception {
        UpdateProductPriceRequest request = UpdateProductPriceRequest.builder()
                .pricePerTrolley(BigDecimal.valueOf(14500.00))
                .effectiveFrom(activePrice.getEffectiveFrom())
                .effectiveTo(null)
                .build();

        mockMvc.perform(put("/api/products/prices/" + activePrice.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.pricePerTrolley").value(14500.0));
    }
}
