package com.brickkiln.management.coal.service;

import com.brickkiln.management.coal.dto.CoalConsumptionResponse;
import com.brickkiln.management.coal.entity.CoalConsumption;
import com.brickkiln.management.coal.entity.CoalStock;
import com.brickkiln.management.coal.repository.CoalConsumptionRepository;
import com.brickkiln.management.coal.repository.CoalStockRepository;
import com.brickkiln.management.employee.entity.Employee;
import com.brickkiln.management.employee.repository.EmployeeRepository;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.production.entity.ProductionBatch;
import com.brickkiln.management.production.repository.ProductionBatchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CoalConsumptionService {

    private final CoalConsumptionRepository consumptionRepository;
    private final CoalStockRepository stockRepository;
    private final ProductionBatchRepository batchRepository;
    private final EmployeeRepository employeeRepository;

    @Transactional(readOnly = true)
    public Page<CoalConsumptionResponse> searchConsumptions(String search, Pageable pageable) {
        Page<CoalConsumption> consumptions;

        if (search != null && !search.isBlank()) {
            consumptions = consumptionRepository.searchByBatchCodeOrShift(search, pageable);
        } else {
            consumptions = consumptionRepository.findAll(pageable);
        }

        return consumptions.map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public CoalConsumptionResponse getConsumptionById(Long id) {
        CoalConsumption consumption = consumptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CoalConsumption", "id", id));
        return mapToResponse(consumption);
    }

    @Transactional
    public CoalConsumptionResponse createConsumption(com.brickkiln.management.coal.dto.CreateCoalConsumptionRequest request) {
        log.info("Creating coal consumption record");

        ProductionBatch batch = null;
        if (request.getBatchId() != null) {
            batch = batchRepository.findById(request.getBatchId())
                    .orElseThrow(() -> new ResourceNotFoundException("ProductionBatch", "id", request.getBatchId()));
        }
        Employee worker = null;
        if (request.getWorkerId() != null) {
            worker = employeeRepository.findById(request.getWorkerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getWorkerId()));
        }

        CoalConsumption consumption = CoalConsumption.builder()
                .consumptionDate(request.getConsumptionDate())
                .batch(batch)
                .worker(worker)
                .quantityConsumedTons(request.getQuantityConsumedTons())
                .shift(request.getShift())
                .remarks(request.getRemarks())
                .build();

        consumption = consumptionRepository.save(consumption);

        updateStockOnConsumption(consumption.getQuantityConsumedTons());

        log.info("Coal consumption created successfully with ID: {}", consumption.getId());
        return mapToResponse(consumption);
    }

    @Transactional(readOnly = true)
    public List<CoalConsumptionResponse> getRecentConsumptions(int limit) {
        return consumptionRepository.findRecent(limit).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private void updateStockOnConsumption(BigDecimal quantityConsumedTons) {
        CoalStock stock = stockRepository.findById(1L)
                .orElseThrow(() -> new ResourceNotFoundException("CoalStock", "id", 1L));

        stock.setTotalConsumedTons(stock.getTotalConsumedTons().add(quantityConsumedTons));
        stock.setClosingStockTons(stock.getOpeningStockTons()
                .add(stock.getTotalPurchasedTons())
                .subtract(stock.getTotalConsumedTons()));
        stockRepository.save(stock);
    }

    private CoalConsumptionResponse mapToResponse(CoalConsumption consumption) {
        Long batchId = consumption.getBatch() != null ? consumption.getBatch().getId() : null;
        Long workerId = consumption.getWorker() != null ? consumption.getWorker().getId() : null;
        return CoalConsumptionResponse.builder()
                .id(consumption.getId())
                .consumptionDate(consumption.getConsumptionDate())
                .batchId(batchId)
                .workerId(workerId)
                .quantityConsumedTons(consumption.getQuantityConsumedTons())
                .shift(consumption.getShift())
                .remarks(consumption.getRemarks())
                .createdAt(consumption.getCreatedAt())
                .updatedAt(consumption.getUpdatedAt())
                .createdBy(consumption.getCreatedBy())
                .updatedBy(consumption.getUpdatedBy())
                .build();
    }
}
