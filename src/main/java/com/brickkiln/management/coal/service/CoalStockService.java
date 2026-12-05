package com.brickkiln.management.coal.service;

import com.brickkiln.management.coal.dto.CoalStockResponse;
import com.brickkiln.management.coal.entity.CoalStock;
import com.brickkiln.management.coal.repository.CoalStockRepository;
import com.brickkiln.management.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class CoalStockService {

    private final CoalStockRepository repository;

    @Transactional(readOnly = true)
    public CoalStockResponse getCoalStock() {
        CoalStock stock = repository.findById(1L)
                .orElseThrow(() -> new ResourceNotFoundException("CoalStock", "id", 1L));
        return mapToResponse(stock);
    }

    @Transactional
    public CoalStockResponse resetStock(BigDecimal openingStock) {
        log.info("Resetting coal stock with opening: {}", openingStock);
        CoalStock stock = repository.findById(1L)
                .orElseThrow(() -> new ResourceNotFoundException("CoalStock", "id", 1L));

        stock.setOpeningStockTons(openingStock);
        stock.setTotalPurchasedTons(BigDecimal.ZERO);
        stock.setTotalConsumedTons(BigDecimal.ZERO);
        stock.setClosingStockTons(openingStock);

        stock = repository.save(stock);
        log.info("Coal stock reset successfully");
        return mapToResponse(stock);
    }

    @Transactional
    public CoalStockResponse updateOpeningStock(BigDecimal openingStock) {
        log.info("Updating coal stock opening to: {}", openingStock);
        CoalStock stock = repository.findById(1L)
                .orElseThrow(() -> new ResourceNotFoundException("CoalStock", "id", 1L));

        stock.setOpeningStockTons(openingStock);
        stock.setClosingStockTons(openingStock
                .add(stock.getTotalPurchasedTons())
                .subtract(stock.getTotalConsumedTons()));

        stock = repository.save(stock);
        log.info("Coal stock opening updated successfully");
        return mapToResponse(stock);
    }

    private CoalStockResponse mapToResponse(CoalStock stock) {
        return CoalStockResponse.builder()
                .id(stock.getId())
                .openingStockTons(stock.getOpeningStockTons())
                .totalPurchasedTons(stock.getTotalPurchasedTons())
                .totalConsumedTons(stock.getTotalConsumedTons())
                .closingStockTons(stock.getClosingStockTons())
                .lastUpdated(stock.getUpdatedAt())
                .updatedBy(stock.getUpdatedBy())
                .build();
    }
}
