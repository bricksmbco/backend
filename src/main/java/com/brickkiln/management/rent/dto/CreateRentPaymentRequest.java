package com.brickkiln.management.rent.dto;

import com.brickkiln.management.rent.entity.RentPayment;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateRentPaymentRequest {

    private Long rentRecordId;

    @Size(max = 50, message = "Payment number must not exceed 50 characters")
    private String paymentNumber;

    @NotNull(message = "Payment date is required")
    private LocalDate paymentDate;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amount;

    @NotNull(message = "Payment mode is required")
    private RentPayment.PaymentMode paymentMode;

    @Size(max = 100, message = "Reference number must not exceed 100 characters")
    private String referenceNumber;

    @Size(max = 1000, message = "Remarks must not exceed 1000 characters")
    private String remarks;

    private RentPayment.PaymentStatus status;
}
