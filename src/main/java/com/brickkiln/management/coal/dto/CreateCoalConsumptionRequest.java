package com.brickkiln.management.coal.dto;

import jakarta.validation.constraints.*;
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
public class CreateCoalConsumptionRequest {

    @NotNull(message = "Consumption date is required")
    private LocalDate consumptionDate;

    @NotNull(message = "Quantity consumed is required")
    @DecimalMin(value = "0.01", message = "Quantity must be positive")
    private BigDecimal quantityConsumedTons;

    private Long batchId;

    @Size(max = 20, message = "Shift must not exceed 20 characters")
    private String shift;

    private Long workerId;

    @Size(max = 500, message = "Remarks must not exceed 500 characters")
    private String remarks;
}
