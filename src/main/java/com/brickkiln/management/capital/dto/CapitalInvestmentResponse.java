package com.brickkiln.management.capital.dto;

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
public class CapitalInvestmentResponse {
    private Long id;
    private String investmentNumber;
    private Integer year;
    private String investorName;
    private String contactMobile;
    private String investmentType;
    private BigDecimal totalAmount;
    private BigDecimal investedAmount;
    private BigDecimal remainingAmount;
    private LocalDate investmentDate;
    private String paymentMode;
    private String referenceNumber;
    private String remarks;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;
}
