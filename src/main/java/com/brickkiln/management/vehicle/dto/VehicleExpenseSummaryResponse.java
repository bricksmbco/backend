package com.brickkiln.management.vehicle.dto;

import com.brickkiln.management.vehicle.entity.VehicleExpense.ExpenseType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Aggregated spend for one vehicle over a date range: the grand total, the
 * number of records, and a per-expense-type breakdown.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleExpenseSummaryResponse {

    private Long vehicleId;
    private String vehicleNumber;
    private String from;
    private String to;
    private BigDecimal totalAmount;
    private long recordCount;
    /** expense type -> total amount, e.g. {"FUEL": 12000.00, "MAINTENANCE": 4500.00} */
    private Map<ExpenseType, BigDecimal> byType;
}
