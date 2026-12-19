package com.brickkiln.management.production.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.inventory.entity.InventoryLocation;
import com.brickkiln.management.inventory.entity.InventoryStock;
import com.brickkiln.management.inventory.entity.InventoryTransaction;
import com.brickkiln.management.inventory.entity.TransactionType;
import com.brickkiln.management.inventory.repository.InventoryLocationRepository;
import com.brickkiln.management.inventory.repository.InventoryStockRepository;
import com.brickkiln.management.inventory.repository.InventoryTransactionRepository;
import com.brickkiln.management.production.entity.ProductionBatch;
import com.brickkiln.management.production.entity.ProductionOutput;
import com.brickkiln.management.production.entity.ProductionStageTransition;
import com.brickkiln.management.production.repository.ProductionBatchRepository;
import com.brickkiln.management.production.repository.ProductionOutputRepository;
import com.brickkiln.management.production.repository.ProductionStageTransitionRepository;
import com.brickkiln.management.product.entity.Product;
import com.brickkiln.management.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductionOutputService {

    private final ProductionBatchRepository batchRepository;
    private final ProductionOutputRepository outputRepository;
    private final ProductionStageTransitionRepository transitionRepository;
    private final ProductRepository productRepository;
    private final InventoryStockRepository stockRepository;
    private final InventoryLocationRepository locationRepository;
    private final InventoryTransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public PagedResponse<ProductionOutput> listAll(Pageable pageable) {
        Page<ProductionOutput> page = outputRepository.findAll(pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public List<ProductionOutput> getByBatchId(Long batchId) {
        return outputRepository.findByBatchId(batchId);
    }

    @Transactional
    public ProductionOutput recordOutput(Long batchId, Long productId, Long quantityBricks, LocalDate sortingDate, String remarks) {
        ProductionBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductionBatch", "id", batchId));

        if (batch.getCurrentStage() != ProductionBatch.ProductionStage.COMPLETED) {
            throw new IllegalStateException("Can only record output for batches in COMPLETED stage");
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        // Get or create default location
        InventoryLocation defaultLocation = locationRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No inventory location configured"));

        ProductionOutput output = ProductionOutput.builder()
                .batch(batch)
                .product(product)
                .quantityBricks(quantityBricks)
                .sortingDate(sortingDate)
                .remarks(remarks)
                .build();

        output = outputRepository.save(output);

        // Update batch produced quantity
        Long currentProduced = batch.getProducedQuantity() != null ? batch.getProducedQuantity() : 0L;
        batch.setProducedQuantity(currentProduced + quantityBricks);
        batchRepository.save(batch);

        // Add to inventory stock
        addToInventory(productId, defaultLocation.getId(), quantityBricks,
                "Production output from batch " + batch.getBatchNumber());

        log.info("Recorded production output: {} bricks of product {} from batch {}", quantityBricks, product.getName(), batch.getBatchNumber());
        return output;
    }

    @Transactional
    public ProductionOutput recordOutputWithLocation(Long batchId, Long productId, Long quantityBricks, Long locationId, LocalDate sortingDate, String remarks) {
        ProductionBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductionBatch", "id", batchId));

        if (batch.getCurrentStage() != ProductionBatch.ProductionStage.COMPLETED) {
            throw new IllegalStateException("Can only record output for batches in COMPLETED stage");
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        InventoryLocation location = locationRepository.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryLocation", "id", locationId));

        ProductionOutput output = ProductionOutput.builder()
                .batch(batch)
                .product(product)
                .quantityBricks(quantityBricks)
                .sortingDate(sortingDate)
                .remarks(remarks)
                .build();

        output = outputRepository.save(output);

        // Update batch produced quantity
        Long currentProduced = batch.getProducedQuantity() != null ? batch.getProducedQuantity() : 0L;
        batch.setProducedQuantity(currentProduced + quantityBricks);
        batchRepository.save(batch);

        // Add to inventory stock
        addToInventory(productId, locationId, quantityBricks,
                "Production output from batch " + batch.getBatchNumber());

        log.info("Recorded production output: {} bricks of product {} from batch {}", quantityBricks, product.getName(), batch.getBatchNumber());
        return output;
    }

    private void addToInventory(Long productId, Long locationId, Long quantityBricks, String notes) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
        InventoryLocation location = locationRepository.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryLocation", "id", locationId));

        Optional<InventoryStock> existingStock = stockRepository.findByProductIdAndLocationId(productId, locationId);

        InventoryStock stock = existingStock.orElseGet(() -> {
            InventoryStock ns = new InventoryStock();
            ns.setProduct(product);
            ns.setLocation(location);
            ns.setQuantityBricks(0L);
            ns.setMinimumThreshold(5000L);
            return ns;
        });

        long newQty = stock.getQuantityBricks() + quantityBricks;
        stock.setQuantityBricks(newQty);
        stockRepository.save(stock);

        InventoryTransaction tx = InventoryTransaction.builder()
                .transactionDate(LocalDate.now())
                .product(product)
                .location(location)
                .transactionType(TransactionType.STOCK_IN)
                .quantityBricks(quantityBricks)
                .quantityDelta(quantityBricks)
                .balanceAfter(newQty)
                .notes(notes)
                .build();
        transactionRepository.save(tx);

        log.info("Added {} bricks to inventory for product {} at location {}", quantityBricks, product.getName(), location.getName());
    }

    @Transactional
    public void completeBatchAndMoveToInventory(Long batchId, Long productId, Long quantityBricks, Long locationId, String remarks) {
        ProductionBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductionBatch", "id", batchId));

        // Advance batch to COMPLETED stage
        batch.setCurrentStage(ProductionBatch.ProductionStage.COMPLETED);
        batch.setStatus(ProductionBatch.BatchStatus.COMPLETED);
        batchRepository.save(batch);

        // Record stage transition
        ProductionStageTransition transition = ProductionStageTransition.builder()
                .batch(batch)
                .fromStage(batch.getCurrentStage().name())
                .toStage(ProductionBatch.ProductionStage.COMPLETED.name())
                .transitionDate(LocalDateTime.now())
                .quantityAtStage(quantityBricks)
                .lossQuantity(0L)
                .remarks(remarks)
                .build();
        transitionRepository.save(transition);

        // Record output and add to inventory
        recordOutputWithLocation(batchId, productId, quantityBricks, locationId, LocalDate.now(), remarks);
    }
}