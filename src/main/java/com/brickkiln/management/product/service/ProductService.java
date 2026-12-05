package com.brickkiln.management.product.service;

import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.inventory.entity.InventoryStock;
import com.brickkiln.management.inventory.repository.InventoryStockRepository;
import com.brickkiln.management.product.dto.CreateProductRequest;
import com.brickkiln.management.product.dto.ProductResponse;
import com.brickkiln.management.product.dto.UpdateProductRequest;
import com.brickkiln.management.product.entity.Product;
import com.brickkiln.management.product.entity.ProductPrice;
import com.brickkiln.management.product.repository.ProductPriceRepository;
import com.brickkiln.management.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductPriceRepository productPriceRepository;
    private final InventoryStockRepository inventoryStockRepository;

    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        log.info("Fetching all products");
        return productRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getActiveProducts() {
        log.info("Fetching active products");
        return productRepository.findByActive(true).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        return mapToResponse(product);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductByCode(String productCode) {
        Product product = productRepository.findByProductCode(productCode)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productCode", productCode));
        return mapToResponse(product);
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        log.info("Creating product: {}", request.getProductCode());

        String productCode = (request.getProductCode() != null && !request.getProductCode().isBlank())
                ? request.getProductCode()
                : generateProductCode();

        productRepository.findByProductCode(productCode).ifPresent(p -> {
            throw new IllegalArgumentException("Product code already exists: " + productCode);
        });

        Product product = Product.builder()
                .productCode(productCode)
                .name(request.getName())
                .description(request.getDescription())
                .bricksPerTrolley(request.getBricksPerTrolley())
                .active(true)
                .build();

        product = productRepository.save(product);
        log.info("Product created successfully: {}", product.getId());
        return mapToResponse(product);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, UpdateProductRequest request) {
        log.info("Updating product with ID: {}", id);

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setBricksPerTrolley(request.getBricksPerTrolley());

        product = productRepository.save(product);
        log.info("Product updated successfully: {}", id);

        return mapToResponse(product);
    }

    /**
     * SOFT DELETE — Industry standard for business/financial systems.
     *
     * Flow:
     * 1. Set product.active = false → product removed from all active lists
     * 2. Zero inventory_stock quantities → shows no stock but records preserved
     *
     * NEVER deletes (preserved forever as audit trail):
     * - product_prices        (financial evidence)
     * - inventory_transactions (immutable audit log)
     * - sales_order_items     (past orders)
     * - dispatches, payments  (historical records)
     *
     * Reversible: admin can re-activate with PATCH /api/products/{id}/activate
     */
    @Transactional
    public void deleteProduct(Long id) {
        log.info("Soft-deleting product with ID: {}", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        // Zero stock quantities — keep records for location audit traceability
        List<InventoryStock> stockRecords = inventoryStockRepository.findByProductId(id);
        stockRecords.forEach(stock -> {
            stock.setQuantityBricks(0L);
            inventoryStockRepository.save(stock);
        });

        // Soft delete: set inactive (does NOT delete the row)
        product.setActive(false);
        productRepository.save(product);
        log.info("Product soft-deleted successfully: {} (active=false)", id);
    }

    @Transactional
    public void activateProduct(Long id) {
        log.info("Activating product: {}", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        product.setActive(true);
        productRepository.save(product);
    }

    @Transactional
    public void deactivateProduct(Long id) {
        log.info("Deactivating product: {}", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        product.setActive(false);
        productRepository.save(product);
    }

    private ProductResponse mapToResponse(Product product) {
        BigDecimal currentPrice = getCurrentPrice(product.getId());

        return ProductResponse.builder()
                .id(product.getId())
                .productCode(product.getProductCode())
                .name(product.getName())
                .description(product.getDescription())
                .bricksPerTrolley(product.getBricksPerTrolley())
                .active(product.isActive())
                .currentPricePerTrolley(currentPrice)
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .createdBy(product.getCreatedBy())
                .updatedBy(product.getUpdatedBy())
                .build();
    }

    private BigDecimal getCurrentPrice(Long productId) {
        List<ProductPrice> activePrices = productPriceRepository.findActivePricesForDate(productId, LocalDate.now());
        return activePrices.isEmpty() ? null : activePrices.get(0).getPricePerTrolley();
    }

    private String generateProductCode() {
        List<Product> existing = productRepository.findAll();
        int maxNum = 0;
        for (Product p : existing) {
            if (p.getProductCode() != null && p.getProductCode().startsWith("PROD-")) {
                try {
                    int num = Integer.parseInt(p.getProductCode().substring(5));
                    if (num > maxNum) maxNum = num;
                } catch (NumberFormatException ignored) {}
            }
        }
        return "PROD-" + String.format("%03d", maxNum + 1);
    }
}
