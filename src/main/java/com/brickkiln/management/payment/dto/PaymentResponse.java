package com.brickkiln.management.payment.dto;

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
public class PaymentResponse {

    private Long id;
    private String paymentNumber;
    private Long customerId;
    private Long orderId;
    private String customerCode;
    private String customerName;
    private String orderNumber;
    private String direction;
    private LocalDate paymentDate;
    private BigDecimal amount;
    private String paymentMode;
    private boolean paymentForPurchase;
    private String purchaseId;
    private String referenceNumber;
    private String paymentType;
    private String status;
    private String remarks;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;
}
