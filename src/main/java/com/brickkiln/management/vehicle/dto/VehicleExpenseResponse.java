package com.brickkiln.management.vehicle.dto;

import com.brickkiln.management.vehicle.entity.VehicleExpense;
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
public class VehicleExpenseResponse {

    private Long id;
    private Long vehicleId;
    private String vehicleNumber;
    private LocalDate expenseDate;
    private VehicleExpense.ExpenseType expenseType;
    private BigDecimal amount;
    private BigDecimal quantity;
    private String unit;
    private String remarks;
    private LocalDateTime createdAt;
    private String createdBy;
}
