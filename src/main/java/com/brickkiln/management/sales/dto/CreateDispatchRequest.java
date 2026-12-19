package com.brickkiln.management.sales.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateDispatchRequest {

    @NotNull(message = "Order ID is required")
    private Long orderId;

    @NotNull(message = "Dispatch date is required")
    private LocalDate dispatchDate;

    private Long vehicleId;
    private Long driverId;
    private String driverName;
    private String loadingLocation;
    private String destination;
    private String remarks;

    @NotNull(message = "Dispatch items are required")
    private List<DispatchItemRequest> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DispatchItemRequest {
        @NotNull(message = "Product ID is required")
        private Long productId;
        @NotNull(message = "Quantity in bricks is required")
        @Positive(message = "Quantity must be positive")
        private Long quantityBricks;
        @DecimalMin(value = "0", message = "Trolley quantity cannot be negative")
        private BigDecimal quantityTrolleys;
        @NotNull(message = "Location ID is required")
        private Long locationId;
    }
}
