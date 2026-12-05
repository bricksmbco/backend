package com.brickkiln.management.rent.dto;

import com.brickkiln.management.rent.entity.RentPayment;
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
public class RentPaymentResponse {
    private Long id;
    private Long rentRecordId;
    private String paymentNumber;
    private LocalDate paymentDate;
    private BigDecimal amount;
    private RentPayment.PaymentMode paymentMode;
    private String referenceNumber;
    private String remarks;
    private RentPayment.PaymentStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;
}
