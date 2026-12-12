package com.brickkiln.management.sales.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderRequest {

    @NotBlank(message = "Order number is required")
    @Size(max = 50)
    private String orderNumber;

    @NotNull(message = "Customer is required")
    private Long customerId;

    @NotNull(message = "Order date is required")
    private LocalDate orderDate;

    private BigDecimal totalAmount;
    private String status;
    private String remarks;

    @Valid
    private List<CreateOrderItemRequest> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateOrderItemRequest {
        @NotNull(message = "Product ID is required")
        private Long productId;
        @NotNull(message = "Quantity in bricks is required")
        @Positive(message = "Quantity must be positive")
        private Long quantityBricks;
        private BigDecimal quantityTrolleys;
        @NotNull(message = "Rate per trolley is required")
        @Positive(message = "Rate must be positive")
        private BigDecimal ratePerTrolley;
    }
}
