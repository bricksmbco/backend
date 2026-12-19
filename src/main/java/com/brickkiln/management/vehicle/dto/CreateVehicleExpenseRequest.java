package com.brickkiln.management.vehicle.dto;

import com.brickkiln.management.vehicle.entity.VehicleExpense.ExpenseType;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Input for recording a vehicle expense (fuel, maintenance, repair, ...).
 * Vehicle id is part of the URL ({@code /api/vehicles/{vehicleId}/expenses});
 * only the expense details come through the body.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateVehicleExpenseRequest {

    @NotNull(message = "Expense date is required")
    private LocalDate expenseDate;

    @NotNull(message = "Expense type is required")
    private ExpenseType expenseType;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be positive")
    private BigDecimal amount;

    @DecimalMin(value = "0.0", message = "Quantity must be non-negative")
    private BigDecimal quantity;

    @Size(max = 20, message = "Unit must not exceed 20 characters")
    private String unit;

    @Size(max = 500, message = "Remarks must not exceed 500 characters")
    private String remarks;
}
