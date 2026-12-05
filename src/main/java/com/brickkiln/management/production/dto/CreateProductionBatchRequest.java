package com.brickkiln.management.production.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
public class CreateProductionBatchRequest {

    @NotBlank(message = "Batch number is required")
    private String batchNumber;

    @NotNull(message = "Production date is required")
    private LocalDate productionDate;

    @NotNull(message = "Raw brick quantity is required")
    @Positive(message = "Quantity must be positive")
    private Long rawBrickQuantity;

    private String productionLocation;
    private BigDecimal soilQuantity;
    private String soilUnit;

    @Builder.Default
    private BigDecimal labourCost = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal tractorCost = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal jcbCost = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal waterElectricityCost = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal otherCost = BigDecimal.ZERO;

    private String remarks;
}
