package com.brickkiln.management.capital.entity;

import com.brickkiln.management.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "capital_investments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CapitalInvestment extends BaseEntity {

    @Column(name = "investment_number", nullable = false, unique = true, length = 50)
    private String investmentNumber;

    @Column(name = "year", nullable = false)
    private Integer year;

    @Column(name = "investor_name", nullable = false, length = 200)
    private String investorName;

    @Column(name = "contact_mobile", length = 20)
    private String contactMobile;

    @Enumerated(EnumType.STRING)
    @Column(name = "investment_type", nullable = false, length = 50)
    private InvestmentType investmentType;

    @Column(name = "total_amount", precision = 18, scale = 2, nullable = false)
    private BigDecimal totalAmount;

    @Column(name = "invested_amount", precision = 18, scale = 2, nullable = false)
    private BigDecimal investedAmount;

    @Column(name = "remaining_amount", precision = 18, scale = 2, nullable = false)
    private BigDecimal remainingAmount;

    @Column(name = "investment_date", nullable = false)
    private LocalDate investmentDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_mode", length = 20)
    private PaymentMode paymentMode;

    @Column(name = "reference_number", length = 100)
    private String referenceNumber;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private Status status = Status.ACTIVE;

    public enum InvestmentType {
        SHARE, LOAN, PARTNERSHIP, OTHER
    }

    public enum PaymentMode {
        CASH, CHEQUE, BANK_TRANSFER, UPI, OTHER
    }

    public enum Status {
        ACTIVE, COMPLETED, CANCELLED
    }

    @PrePersist
    @PreUpdate
    private void calculateRemaining() {
        this.remainingAmount = this.totalAmount.subtract(this.investedAmount);
        if (this.remainingAmount.compareTo(BigDecimal.ZERO) <= 0) {
            this.status = Status.COMPLETED;
        }
    }
}
