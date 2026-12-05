package com.brickkiln.management.supplier.dto;

import com.brickkiln.management.supplier.entity.Supplier;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateSupplierRequest {

    @Size(max = 50, message = "Supplier code must not exceed 50 characters")
    private String supplierCode;

    @NotBlank(message = "Name is required")
    @Size(max = 200, message = "Name must not exceed 200 characters")
    private String name;

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Mobile number must be 10 digits")
    private String mobile;

    private String address;
    private String gstin;

    @NotNull(message = "Supplier type is required")
    private Supplier.SupplierType supplierType;

    @DecimalMin(value = "0.0", message = "Opening balance must be non-negative")
    private BigDecimal openingBalance;
}
