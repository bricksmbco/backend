package com.brickkiln.management.coal.dto;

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
public class CreateCoalPurchaseRequest {

    @NotNull(message = "Purchase date is required")
    private LocalDate purchaseDate;

    @NotNull(message = "Supplier ID is required")
    private Long supplierId;

    @NotBlank(message = "Purchase number is required")
    @Size(max = 50, message = "Purchase number must not exceed 50 characters")
    private String purchaseNumber;

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.01", message = "Quantity must be positive")
    private BigDecimal quantityTons;

    @NotNull(message = "Price per ton is required")
    @DecimalMin(value = "0.01", message = "Price must be positive")
    private BigDecimal pricePerTon;

    @DecimalMin(value = "0.0", message = "Total amount must be non-negative")
    private BigDecimal totalAmount;

    @DecimalMin(value = "0.0", message = "Transportation cost must be non-negative")
    private BigDecimal transportationCost;

    @DecimalMin(value = "0.0", message = "Loading/unloading cost must be non-negative")
    private BigDecimal loadingUnloadingCost;

    @Size(max = 50, message = "Truck number must not exceed 50 characters")
    private String truckNumber;

    @Size(max = 500, message = "Remarks must not exceed 500 characters")
    private String remarks;
}
