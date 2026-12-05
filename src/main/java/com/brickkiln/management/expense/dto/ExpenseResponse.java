package com.brickkiln.management.expense.dto;

import com.brickkiln.management.expense.entity.Expense;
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
public class ExpenseResponse {
    private Long id;
    private String expenseNumber;
    private LocalDate expenseDate;
    private Expense.ExpenseCategory category;
    private BigDecimal amount;
    private Long supplierId;
    private String supplierName;
    private Long employeeId;
    private String employeeName;
    private Long batchId;
    private String batchNumber;
    private String description;
    private Expense.PaymentMode paymentMode;
    private String referenceNumber;
    private Expense.ExpenseStatus status;
    private String remarks;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;
}
