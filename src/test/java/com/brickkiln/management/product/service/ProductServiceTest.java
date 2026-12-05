package com.brickkiln.management.product.service;

import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.product.dto.ProductResponse;
import com.brickkiln.management.product.dto.UpdateProductRequest;
import com.brickkiln.management.product.entity.Product;
import com.brickkiln.management.product.entity.ProductPrice;
import com.brickkiln.management.product.repository.ProductPriceRepository;
import com.brickkiln.management.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductPriceRepository productPriceRepository;

    @InjectMocks
    private ProductService productService;

    private Product product;
    private ProductPrice productPrice;

    @BeforeEach
    void setUp() {
        product = Product.builder()
                .productCode("QUALITY_1")
                .name("Quality 1 Bricks")
                .description("Premium quality bricks")
                .bricksPerTrolley(1500)
                .active(true)
                .prices(new ArrayList<>())
                .build();
        product.setId(1L);

        productPrice = ProductPrice.builder()
                .product(product)
                .pricePerTrolley(BigDecimal.valueOf(13500.00))
                .effectiveFrom(LocalDate.of(2025, 1, 1))
                .effectiveTo(null)
                .build();
        productPrice.setId(10L);
    }

    @Test
    void testGetAllProducts_Success() {
        when(productRepository.findAll()).thenReturn(List.of(product));
        when(productPriceRepository.findActivePricesForDate(eq(1L), any(LocalDate.class)))
                .thenReturn(List.of(productPrice));

        List<ProductResponse> responses = productService.getAllProducts();

        assertNotNull(responses);
        assertEquals(1, responses.size());
        assertEquals("QUALITY_1", responses.get(0).getProductCode());
        assertEquals(BigDecimal.valueOf(13500.00), responses.get(0).getCurrentPricePerTrolley());
    }

    @Test
    void testGetActiveProducts_Success() {
        when(productRepository.findByActive(true)).thenReturn(List.of(product));
        when(productPriceRepository.findActivePricesForDate(eq(1L), any(LocalDate.class)))
                .thenReturn(List.of(productPrice));

        List<ProductResponse> responses = productService.getActiveProducts();

        assertNotNull(responses);
        assertEquals(1, responses.size());
        assertTrue(responses.get(0).isActive());
    }

    @Test
    void testGetProductById_Success() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productPriceRepository.findActivePricesForDate(eq(1L), any(LocalDate.class)))
                .thenReturn(List.of(productPrice));

        ProductResponse response = productService.getProductById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Quality 1 Bricks", response.getName());
    }

    @Test
    void testGetProductById_NotFound_ThrowsException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> {
            productService.getProductById(99L);
        });
    }

    @Test
    void testGetProductByCode_Success() {
        when(productRepository.findByProductCode("QUALITY_1")).thenReturn(Optional.of(product));
        when(productPriceRepository.findActivePricesForDate(eq(1L), any(LocalDate.class)))
                .thenReturn(List.of(productPrice));

        ProductResponse response = productService.getProductByCode("QUALITY_1");

        assertNotNull(response);
        assertEquals("QUALITY_1", response.getProductCode());
    }

    @Test
    void testUpdateProduct_Success() {
        UpdateProductRequest updateRequest = UpdateProductRequest.builder()
                .name("Super Quality 1")
                .description("Updated description")
                .bricksPerTrolley(1600)
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(productPriceRepository.findActivePricesForDate(eq(1L), any(LocalDate.class)))
                .thenReturn(List.of(productPrice));

        ProductResponse response = productService.updateProduct(1L, updateRequest);

        assertNotNull(response);
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    void testActivateProduct_Success() {
        product.setActive(false);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.activateProduct(1L);

        assertTrue(product.isActive());
        verify(productRepository, times(1)).save(product);
    }

    @Test
    void testDeactivateProduct_Success() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.deactivateProduct(1L);

        assertFalse(product.isActive());
        verify(productRepository, times(1)).save(product);
    }
}
