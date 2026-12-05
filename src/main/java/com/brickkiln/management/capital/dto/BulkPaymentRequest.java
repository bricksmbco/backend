package com.brickkiln.management.capital.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkPaymentRequest {
    private Long investmentId;
    private Double amount;
    private String paymentMode;
    private String referenceNumber;
    private String remarks;
}
