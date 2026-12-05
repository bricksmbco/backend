package com.brickkiln.management.production.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductionBatchDto {
    private Long id;
    private String batchNumber;
    private LocalDate productionDate;
    private Long rawBrickQuantity;
    private String productionLocation;
    private BigDecimal soilQuantity;
    private String soilUnit;
    private BigDecimal labourCost;
    private BigDecimal tractorCost;
    private BigDecimal jcbCost;
    private BigDecimal waterElectricityCost;
    private BigDecimal otherCost;
    private BigDecimal totalProductionCost;
    private String currentStage;
    private String status;
    private String remarks;
    private LocalDate createdAt;
    private LocalDate updatedAt;
}
