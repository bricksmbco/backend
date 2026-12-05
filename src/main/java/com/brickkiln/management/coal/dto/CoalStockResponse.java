package com.brickkiln.management.coal.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoalStockResponse {
    private Long id;
    private BigDecimal openingStockTons;
    private BigDecimal totalPurchasedTons;
    private BigDecimal totalConsumedTons;
    private BigDecimal closingStockTons;
    private LocalDateTime lastUpdated;
    private String updatedBy;
}
