package com.brickkiln.management.wastage.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.production.entity.ProductionBatch;
import com.brickkiln.management.production.repository.ProductionBatchRepository;
import com.brickkiln.management.wastage.entity.WastageTransaction;
import com.brickkiln.management.wastage.repository.WastageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class WastageService {

    private final WastageRepository repository;
    private final ProductionBatchRepository batchRepository;

    @Transactional(readOnly = true)
    public PagedResponse<WastageTransaction> listAll(Pageable pageable) {
        Page<WastageTransaction> page = repository.findAll(pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public WastageTransaction getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("WastageTransaction", "id", id));
    }

    @Transactional(readOnly = true)
    public PagedResponse<WastageTransaction> findByDateRange(LocalDate start, LocalDate end, Pageable pageable) {
        Page<WastageTransaction> page = repository.findByDateRange(start, end, pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public PagedResponse<WastageTransaction> findByBatchId(Long batchId, Pageable pageable) {
        Page<WastageTransaction> page = repository.findByBatchId(batchId, pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public Long getTotalWastageQuantity(LocalDate start, LocalDate end) {
        return repository.getTotalWastageQuantity(start, end);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalWastageCost(LocalDate start, LocalDate end) {
        return repository.getTotalWastageCost(start, end);
    }

    @Transactional
    public WastageTransaction create(WastageTransaction transaction) {
        if (transaction.getBatch() != null && transaction.getBatch().getId() != null) {
            ProductionBatch batch = batchRepository.findById(transaction.getBatch().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("ProductionBatch", "id", transaction.getBatch().getId()));
            transaction.setBatch(batch);
        }
        log.info("Creating wastage transaction");
        return repository.save(transaction);
    }

    @Transactional
    public WastageTransaction update(Long id, WastageTransaction updates) {
        WastageTransaction t = getById(id);
        if (updates.getWasteDate() != null) t.setWasteDate(updates.getWasteDate());
        if (updates.getQuantityBricks() != null) t.setQuantityBricks(updates.getQuantityBricks());
        if (updates.getWastageStage() != null) t.setWastageStage(updates.getWastageStage());
        if (updates.getQuality() != null) t.setQuality(updates.getQuality());
        if (updates.getReason() != null) t.setReason(updates.getReason());
        if (updates.getEstimatedCost() != null) t.setEstimatedCost(updates.getEstimatedCost());
        if (updates.getRemarks() != null) t.setRemarks(updates.getRemarks());
        return repository.save(t);
    }

    @Transactional
    public void delete(Long id) {
        WastageTransaction t = getById(id);
        repository.delete(t);
        log.info("Deleted wastage transaction {}", id);
    }
}
