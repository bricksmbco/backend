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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductPriceService {

    private final ProductPriceRepository productPriceRepository;
    private final ProductRepository productRepository;

    @Transactional
    public ProductPriceResponse addPrice(Long productId, CreateProductPriceRequest request) {
        log.info("Adding price for product ID: {}", productId);

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        // Validate date logic
        if (request.getEffectiveTo() != null &&
                request.getEffectiveFrom().isAfter(request.getEffectiveTo())) {
            throw new BusinessException("Effective from date must be before effective to date");
        }

        // Check for overlapping date ranges. Done in Java rather than a single
        // JPQL: the previous query used ":param IS NULL OR col <> :param"
        // patterns that PostgreSQL cannot type-infer, so it threw
        // "could not determine data type of parameter" whenever effectiveTo
        // was involved. effectiveFrom is never null; effectiveTo null == open-ended.
        List<ProductPrice> existing =
                productPriceRepository.findByProductIdOrderByEffectiveFromDesc(productId);
        boolean overlap = existing.stream()
                .anyMatch(p -> overlaps(
                        request.getEffectiveFrom(), request.getEffectiveTo(),
                        p.getEffectiveFrom(), p.getEffectiveTo()));
        if (overlap) {
            throw new BusinessException("Price date range overlaps with existing price entry");
        }

        ProductPrice price = ProductPrice.builder()
                .product(product)
                .pricePerTrolley(request.getPricePerTrolley())
                .effectiveFrom(request.getEffectiveFrom())
                .effectiveTo(request.getEffectiveTo())
                .build();

        price = productPriceRepository.save(price);
        log.info("Price added successfully for product: {}", productId);

        return mapToResponse(price);
    }

    @Transactional
    public ProductPriceResponse updatePrice(Long priceId, UpdateProductPriceRequest request) {
        log.info("Updating price with ID: {}", priceId);

        ProductPrice price = productPriceRepository.findById(priceId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductPrice", "id", priceId));

        // Validate date logic
        if (request.getEffectiveTo() != null &&
                request.getEffectiveFrom().isAfter(request.getEffectiveTo())) {
            throw new BusinessException("Effective from date must be before effective to date");
        }

        // Check for overlapping date ranges, excluding the price being updated.
        // Same rationale as addPrice: the JPQL version was not null-safe on
        // PostgreSQL and threw "could not determine data type of parameter".
        List<ProductPrice> existing =
                productPriceRepository.findByProductIdOrderByEffectiveFromDesc(price.getProduct().getId());
        boolean overlap = existing.stream()
                .filter(p -> !p.getId().equals(priceId))
                .anyMatch(p -> overlaps(
                        request.getEffectiveFrom(), request.getEffectiveTo(),
                        p.getEffectiveFrom(), p.getEffectiveTo()));
        if (overlap) {
            throw new BusinessException("Price date range overlaps with existing price entry");
        }

        price.setPricePerTrolley(request.getPricePerTrolley());
        price.setEffectiveFrom(request.getEffectiveFrom());
        price.setEffectiveTo(request.getEffectiveTo());

        price = productPriceRepository.save(price);
        log.info("Price updated successfully: {}", priceId);

        return mapToResponse(price);
    }

    /**
     * True when two price date-ranges overlap. A null "to" date means the
     * price is open-ended (still in effect). effectiveFrom is always present.
     */
    private boolean overlaps(LocalDate aFrom, LocalDate aTo, LocalDate bFrom, LocalDate bTo) {
        // Two half-open/overlapping intervals [aFrom, aTo] and [bFrom, bTo]
        // overlap when each starts on-or-before the other ends.
        boolean aBeforeB = aFrom.isBefore(bFrom);
        boolean bBeforeA = bFrom.isBefore(aFrom);
        // If the ranges share a start date, they overlap.
        if (!aBeforeB && !bBeforeA) {
            return true;
        }
        // a starts before b: overlap if a ends on-or-after b starts
        if (aBeforeB) {
            return aTo == null || !aTo.isBefore(bFrom);
        }
        // b starts before a: overlap if b ends on-or-after a starts
        return bTo == null || !bTo.isBefore(aFrom);
    }

    @Transactional(readOnly = true)
    public List<ProductPriceResponse> getPriceHistory(Long productId) {
        log.info("Fetching price history for product: {}", productId);

        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", "id", productId);
        }

        return productPriceRepository.findByProductIdOrderByEffectiveFromDesc(productId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ProductPriceResponse getCurrentPrice(Long productId) {
        log.info("Fetching current price for product: {}", productId);

        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", "id", productId);
        }

        List<ProductPrice> activePrices = productPriceRepository.findActivePricesForDate(productId, LocalDate.now());

        if (activePrices.isEmpty()) {
            throw new ResourceNotFoundException("ProductPrice", "productId", productId);
        }

        return mapToResponse(activePrices.get(0));
    }

    @Transactional(readOnly = true)
    public ProductPriceResponse getPriceById(Long priceId) {
        ProductPrice price = productPriceRepository.findById(priceId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductPrice", "id", priceId));
        return mapToResponse(price);
    }

    @Transactional
    public void deletePrice(Long priceId) {
        log.info("Deleting product price with ID: {}", priceId);
        ProductPrice price = productPriceRepository.findById(priceId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductPrice", "id", priceId));
        productPriceRepository.delete(price);
        log.info("Product price deleted successfully: {}", priceId);
    }

    private ProductPriceResponse mapToResponse(ProductPrice price) {
        Product product = price.getProduct();
        LocalDate today = LocalDate.now();
        boolean isActive = !price.getEffectiveFrom().isAfter(today) &&
                (price.getEffectiveTo() == null || !price.getEffectiveTo().isBefore(today));

        BigDecimal pricePerBrick = price.getPricePerTrolley()
                .divide(BigDecimal.valueOf(product.getBricksPerTrolley()), 4, RoundingMode.HALF_UP);

        return ProductPriceResponse.builder()
                .id(price.getId())
                .productId(product.getId())
                .productCode(product.getProductCode())
                .productName(product.getName())
                .pricePerTrolley(price.getPricePerTrolley())
                .pricePerBrick(pricePerBrick)
                .effectiveFrom(price.getEffectiveFrom())
                .effectiveTo(price.getEffectiveTo())
                .active(isActive)
                .createdAt(price.getCreatedAt())
                .updatedAt(price.getUpdatedAt())
                .createdBy(price.getCreatedBy())
                .updatedBy(price.getUpdatedBy())
                .build();
    }
}
