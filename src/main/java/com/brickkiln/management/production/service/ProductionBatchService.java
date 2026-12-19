package com.brickkiln.management.production.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.production.entity.ProductionBatch;
import com.brickkiln.management.production.repository.ProductionBatchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductionBatchService {

    private final ProductionBatchRepository repository;

    @Transactional(readOnly = true)
    public PagedResponse<ProductionBatch> listAll(Pageable pageable) {
        Page<ProductionBatch> page = repository.findAll(pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public ProductionBatch getBatchById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ProductionBatch", "id", id));
    }

    @Transactional(readOnly = true)
    public ProductionBatch getBatchByNumber(String batchNumber) {
        return repository.findByBatchNumber(batchNumber)
                .orElseThrow(() -> new ResourceNotFoundException("ProductionBatch", "batchNumber", batchNumber));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductionBatch> findByDateRange(LocalDate start, LocalDate end, Pageable pageable) {
        Page<ProductionBatch> page = repository.findByDateRange(start, end, pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductionBatch> findByCurrentStage(ProductionBatch.ProductionStage stage, Pageable pageable) {
        Page<ProductionBatch> page = repository.findByCurrentStage(stage, pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional
    public ProductionBatch createBatch(ProductionBatch batch) {
        log.info("Creating production batch: {}", batch.getBatchNumber());
        return repository.save(batch);
    }

    @Transactional
    public ProductionBatch updateBatchStage(Long id, ProductionBatch.ProductionStage stage) {
        log.info("Updating batch {} stage to {}", id, stage);
        ProductionBatch batch = getBatchById(id);

        if (!ProductionBatch.canTransition(batch.getCurrentStage(), stage)) {
            throw new IllegalStateException(
                String.format("Cannot transition from %s to %s", batch.getCurrentStage(), stage)
            );
        }

        batch.setCurrentStage(stage);

        // Auto-update status based on stage
        if (stage == ProductionBatch.ProductionStage.COMPLETED) {
            batch.setStatus(ProductionBatch.BatchStatus.COMPLETED);
        } else if (stage == ProductionBatch.ProductionStage.RAW) {
            batch.setStatus(ProductionBatch.BatchStatus.ACTIVE);
        }

        return repository.save(batch);
    }

    @Transactional
    public ProductionBatch updateBatchStatus(Long id, ProductionBatch.BatchStatus status) {
        log.info("Updating batch {} status to {}", id, status);
        ProductionBatch batch = getBatchById(id);
        batch.setStatus(status);
        return repository.save(batch);
    }

    @Transactional(readOnly = true)
    public long countActiveBatches() {
        return repository.countActiveBatches();
    }
}
