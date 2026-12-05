package com.brickkiln.management.coal.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoalConsumptionResponse {
    private Long id;
    private LocalDate consumptionDate;
    private Long batchId;
    private String batchCode;
    private Long workerId;
    private String workerName;
    private BigDecimal quantityConsumedTons;
    private String shift;
    private String remarks;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;
}
