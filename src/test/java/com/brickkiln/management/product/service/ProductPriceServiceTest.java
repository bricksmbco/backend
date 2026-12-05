package com.brickkiln.management.product.service;

import com.brickkiln.management.exception.BusinessException;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.product.dto.CreateProductPriceRequest;
import com.brickkiln.management.product.dto.ProductPriceResponse;
import com.brickkiln.management.product.dto.UpdateProductPriceRequest;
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
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductPriceServiceTest {

    @Mock
    private ProductPriceRepository productPriceRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductPriceService productPriceService;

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
                .build();
        product.setId(1L);

        productPrice = ProductPrice.builder()
                .product(product)
                .pricePerTrolley(BigDecimal.valueOf(15000.00))
                .effectiveFrom(LocalDate.of(2025, 1, 1))
                .effectiveTo(null)
                .build();
        productPrice.setId(10L);
    }

    @Test
    void testAddPrice_Success() {
        CreateProductPriceRequest request = CreateProductPriceRequest.builder()
                .pricePerTrolley(BigDecimal.valueOf(15000.00))
                .effectiveFrom(LocalDate.of(2025, 1, 1))
                .effectiveTo(null)
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productPriceRepository.findOverlappingPrices(eq(1L), any(LocalDate.class), any(), any()))
                .thenReturn(Collections.emptyList());
        when(productPriceRepository.save(any(ProductPrice.class))).thenReturn(productPrice);

        ProductPriceResponse response = productPriceService.addPrice(1L, request);

        assertNotNull(response);
        assertEquals(BigDecimal.valueOf(15000.00), response.getPricePerTrolley());
        assertEquals(new BigDecimal("10.0000"), response.getPricePerBrick());
        verify(productPriceRepository, times(1)).save(any(ProductPrice.class));
    }

    @Test
    void testAddPrice_InvalidDateRange_ThrowsException() {
        CreateProductPriceRequest request = CreateProductPriceRequest.builder()
                .pricePerTrolley(BigDecimal.valueOf(15000.00))
                .effectiveFrom(LocalDate.of(2025, 5, 1))
                .effectiveTo(LocalDate.of(2025, 1, 1)) // before effectiveFrom
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThrows(BusinessException.class, () -> {
            productPriceService.addPrice(1L, request);
        });

        verify(productPriceRepository, never()).save(any(ProductPrice.class));
    }

    @Test
    void testAddPrice_OverlappingDateRange_ThrowsException() {
        CreateProductPriceRequest request = CreateProductPriceRequest.builder()
                .pricePerTrolley(BigDecimal.valueOf(15000.00))
                .effectiveFrom(LocalDate.of(2025, 1, 1))
                .effectiveTo(null)
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productPriceRepository.findOverlappingPrices(eq(1L), any(LocalDate.class), any(), any()))
                .thenReturn(List.of(productPrice));

        assertThrows(BusinessException.class, () -> {
            productPriceService.addPrice(1L, request);
        });

        verify(productPriceRepository, never()).save(any(ProductPrice.class));
    }

    @Test
    void testUpdatePrice_Success() {
        UpdateProductPriceRequest request = UpdateProductPriceRequest.builder()
                .pricePerTrolley(BigDecimal.valueOf(16000.00))
                .effectiveFrom(LocalDate.of(2025, 1, 1))
                .effectiveTo(LocalDate.of(2025, 12, 31))
                .build();

        when(productPriceRepository.findById(10L)).thenReturn(Optional.of(productPrice));
        when(productPriceRepository.findOverlappingPrices(eq(1L), any(LocalDate.class), any(), eq(10L)))
                .thenReturn(Collections.emptyList());
        when(productPriceRepository.save(any(ProductPrice.class))).thenReturn(productPrice);

        ProductPriceResponse response = productPriceService.updatePrice(10L, request);

        assertNotNull(response);
        verify(productPriceRepository, times(1)).save(any(ProductPrice.class));
    }

    @Test
    void testGetPriceHistory_Success() {
        when(productRepository.existsById(1L)).thenReturn(true);
        when(productPriceRepository.findByProductIdOrderByEffectiveFromDesc(1L)).thenReturn(List.of(productPrice));

        List<ProductPriceResponse> history = productPriceService.getPriceHistory(1L);

        assertNotNull(history);
        assertEquals(1, history.size());
        assertEquals(BigDecimal.valueOf(15000.00), history.get(0).getPricePerTrolley());
    }

    @Test
    void testGetCurrentPrice_Success() {
        when(productRepository.existsById(1L)).thenReturn(true);
        when(productPriceRepository.findActivePricesForDate(eq(1L), any(LocalDate.class))).thenReturn(List.of(productPrice));

        ProductPriceResponse response = productPriceService.getCurrentPrice(1L);

        assertNotNull(response);
        assertEquals(BigDecimal.valueOf(15000.00), response.getPricePerTrolley());
    }

    @Test
    void testGetCurrentPrice_NotFound_ThrowsException() {
        when(productRepository.existsById(1L)).thenReturn(true);
        when(productPriceRepository.findActivePricesForDate(eq(1L), any(LocalDate.class))).thenReturn(Collections.emptyList());

        assertThrows(ResourceNotFoundException.class, () -> {
            productPriceService.getCurrentPrice(1L);
        });
    }
}
