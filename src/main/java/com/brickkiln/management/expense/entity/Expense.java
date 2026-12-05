package com.brickkiln.management.expense.entity;

import com.brickkiln.management.common.BaseEntity;
import com.brickkiln.management.employee.entity.Employee;
import com.brickkiln.management.production.entity.ProductionBatch;
import com.brickkiln.management.supplier.entity.Supplier;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "expenses")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Expense extends BaseEntity {

    @Column(name = "expense_number", nullable = false, unique = true, length = 50)
    private String expenseNumber;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private ExpenseCategory category;

    @Column(name = "amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal amount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id")
    private ProductionBatch batch;

    @Column(name = "description", length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_mode", length = 20)
    private PaymentMode paymentMode;

    @Column(name = "reference_number", length = 100)
    private String referenceNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private ExpenseStatus status = ExpenseStatus.ACTIVE;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    public enum ExpenseCategory {
        COAL, SOIL, TRACTOR, JCB, LABOUR, ELECTRICITY,
        DIESEL, PETROL, LAND_RENT, CHIMNEY_RENT, VEHICLE,
        FOOD, REPAIR, MAINTENANCE, OTHER
    }

    public enum PaymentMode {
        CASH, UPI, BANK_TRANSFER, CHEQUE, OTHER
    }

    public enum ExpenseStatus {
        ACTIVE, CANCELLED, REVERSED
    }
}
