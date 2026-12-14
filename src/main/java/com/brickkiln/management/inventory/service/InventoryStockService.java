package com.brickkiln.management.inventory.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.inventory.entity.InventoryLocation;
import com.brickkiln.management.inventory.entity.InventoryStock;
import com.brickkiln.management.inventory.entity.InventoryTransaction;
import com.brickkiln.management.inventory.entity.TransactionType;
import com.brickkiln.management.inventory.repository.InventoryLocationRepository;
import com.brickkiln.management.inventory.repository.InventoryStockRepository;
import com.brickkiln.management.inventory.repository.InventoryTransactionRepository;
import com.brickkiln.management.product.entity.Product;
import com.brickkiln.management.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryStockService {

    private final InventoryStockRepository stockRepository;
    private final InventoryLocationRepository locationRepository;
    private final ProductRepository productRepository;
    private final InventoryTransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public PagedResponse<InventoryStock> listAll(Pageable pageable) {
        Page<InventoryStock> page = stockRepository.findAllWithDetails(pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public InventoryStock getById(Long id) {
        return stockRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryStock", "id", id));
    }

    @Transactional(readOnly = true)
    public List<InventoryStock> getByProductId(Long productId) {
        return stockRepository.findByProductId(productId);
    }

    @Transactional(readOnly = true)
    public List<InventoryStock> getByLocationId(Long locationId) {
        return stockRepository.findByLocationId(locationId);
    }

    @Transactional(readOnly = true)
    public List<InventoryStock> findLowStockAlerts() {
        return stockRepository.findLowStockAlerts();
    }

    @Transactional(readOnly = true)
    public Optional<InventoryStock> findByProductAndLocation(Long productId, Long locationId) {
        return stockRepository.findByProductIdAndLocationId(productId, locationId);
    }

    @Transactional
    public InventoryStock adjustStock(Long productId, Long locationId, Long quantityDelta, String reason) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
        InventoryLocation location = locationRepository.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryLocation", "id", locationId));

        InventoryStock stock = stockRepository.findByProductIdAndLocationId(productId, locationId)
                .orElseGet(() -> {
                    InventoryStock ns = new InventoryStock();
                    ns.setProduct(product);
                    ns.setLocation(location);
                    ns.setQuantityBricks(0L);
                    ns.setMinimumThreshold(5000L);
                    return ns;
                });

        long newQty = Math.max(0, stock.getQuantityBricks() + quantityDelta);
        stock.setQuantityBricks(newQty);
        stock = stockRepository.save(stock);

        TransactionType type = quantityDelta >= 0 ? TransactionType.STOCK_IN : TransactionType.STOCK_OUT;
        InventoryTransaction tx = InventoryTransaction.builder()
                .transactionDate(LocalDate.now())
                .product(product)
                .location(location)
                .transactionType(type)
                .quantityBricks(Math.abs(quantityDelta))
                .quantityDelta(quantityDelta)
                .balanceAfter(newQty)
                .notes(reason != null ? reason : "")
                .build();
        transactionRepository.save(tx);

        log.info("Adjusted stock for product {} at location {}: delta={}, newQty={}",
                productId, locationId, quantityDelta, newQty);
        return stock;
    }

    @Transactional
    public InventoryStock createOrUpdateStock(Long productId, Long locationId, Long quantityBricks,
                                              Long minimumThreshold, String notes) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
        InventoryLocation location = locationRepository.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryLocation", "id", locationId));

        InventoryStock stock = stockRepository.findByProductIdAndLocationId(productId, locationId)
                .orElseGet(() -> {
                    InventoryStock ns = new InventoryStock();
                    ns.setProduct(product);
                    ns.setLocation(location);
                    return ns;
                });

        stock.setQuantityBricks(quantityBricks);
        if (minimumThreshold != null) stock.setMinimumThreshold(minimumThreshold);
        stock = stockRepository.save(stock);

        InventoryTransaction tx = InventoryTransaction.builder()
                .transactionDate(LocalDate.now())
                .product(product)
                .location(location)
                .transactionType(TransactionType.ADJUSTMENT)
                .quantityBricks(quantityBricks)
                .quantityDelta(quantityBricks)
                .balanceAfter(quantityBricks)
                .notes(notes != null ? notes : "Initial stock")
                .build();
        transactionRepository.save(tx);

        log.info("Created/updated stock for product {} at location {}: qty={}", productId, locationId, quantityBricks);
        return stock;
    }

    @Transactional(readOnly = true)
    public Long getTotalStockByProduct(Long productId) {
        return stockRepository.findByProductId(productId).stream()
                .mapToLong(s -> s.getQuantityBricks() != null ? s.getQuantityBricks() : 0L)
                .sum();
    }

    @Transactional(readOnly = true)
    public long countLowStockItems() {
        return stockRepository.findLowStockAlerts().size();
    }
}
